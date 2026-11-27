package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.vertx.mutiny.sqlclient.Pool;
import io.vertx.mutiny.sqlclient.Row;
import io.vertx.mutiny.sqlclient.RowSet;
import io.vertx.mutiny.sqlclient.Tuple;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Objects;
import org.jboss.logging.Logger;

/**
 * The {@link SqlSearchRetrieveAdapter} fires requests to all configured SQL data sources in parallel and merges their
 * responses back together again.
 */
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
@ApplicationScoped
public class SqlSearchRetrieveAdapter implements SearchRetrieveAdapter {

	private static final Logger LOG = Logger.getLogger(SqlSearchRetrieveAdapter.class);

	final SRUDiagnosticContext diagnosticContext;
	final SqlBackendRegistry backendRegistry;
	final Instance<QueryBuilder<? extends Query<?>, SqlQuerySpec, SqlConfigMapping.Backend>> queryBuilders;
	final Instance<DataView<RowSet<? extends Row>, SqlConfigMapping.Backend>> dataViews;

	@Inject
	public SqlSearchRetrieveAdapter(
			SRUDiagnosticContext diagnosticContext,
			SqlBackendRegistry backendRegistry,
			Instance<QueryBuilder<? extends Query<?>, SqlQuerySpec, SqlConfigMapping.Backend>> queryBuilders,
			Instance<DataView<RowSet<? extends Row>, SqlConfigMapping.Backend>> dataViews) {
		this.diagnosticContext = diagnosticContext;
		this.backendRegistry = backendRegistry;
		this.queryBuilders = queryBuilders;
		this.dataViews = dataViews;
	}

	@Override
	public Multi<SearchBatch> searchRetrieve(Query<?> query) {
		// get common query builder
		QueryBuilder<Query<?>, SqlQuerySpec, SqlConfigMapping.Backend> queryBuilder = getQueryBuilder(query);
		if (queryBuilder == null) {
			LOG.errorf("bean lookup error: missing SQL QueryBuilder for %s", query.queryType());
			diagnosticContext.add(
					SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
					"missing adapter for " + query.queryType() + " to SQL");
			return Multi.createFrom().empty();
		}
		// fire requests in parallel
		return Multi.createFrom()
				.iterable(backendRegistry.all())
				.onItem()
				.transformToMultiAndMerge(target -> executeSingle(query, target, queryBuilder));
	}

	protected Multi<SearchBatch> executeSingle(
			Query<?> query,
			SqlBackendRegistry.SqlTarget<? extends Pool> target,
			QueryBuilder<Query<?>, SqlQuerySpec, SqlConfigMapping.Backend> queryBuilder) {
		SqlQuerySpec spec = queryBuilder.build(query, target.config());

		Long pageSite = 25L;
		Long offset = 0L;

		String countSql =
				"SELECT COUNT(*) FROM " + target.config().basicSearch().table() + " WHERE " + spec.whereClause() + ";";
		LOG.debugf(
				"SQL for count query: %s  -- to be parameterized with: %s",
				countSql, Tuple.tuple(spec.parameters()).deepToString());
		Uni<Long> countUni = target.pool()
				.preparedQuery(countSql)
				.execute(Tuple.tuple(spec.parameters())) // <--- this emits a failure
				.onItem()
				.invoke(ignore -> LOG.debugf("instance of %s", ignore.getClass().getName()))
				.onItem()
				.transform(this::getCount)
				.onFailure()
				.invoke(e -> {
					LOG.errorf("error in count query: %s", e.getMessage());
				})
				.onFailure()
				.recoverWithItem(0L);

		String recordSql = "SELECT " + target.config().basicSearch().select() + " FROM "
				+ target.config().basicSearch().table()
				+ " WHERE " + spec.whereClause()
				+ " LIMIT ? OFFSET ? ;";
		LOG.debugf(
				"SQL for record query: %s  -- to be parametrized with: %s",
				recordSql,
				Tuple.tuple(spec.parameters()).addLong(pageSite).addLong(offset).deepToString());
		Uni<List<RecordDefinition>> recordsUni = target.pool()
				.preparedQuery(recordSql)
				.execute(Tuple.tuple(spec.parameters()).addLong(pageSite).addLong(offset))
				.onItem()
				.transform(rows -> Objects.requireNonNull(getDataView()).toXml(rows, target.config()))
				.onFailure()
				.invoke(e -> {
					LOG.errorf("error in records query: %s", e.getMessage());
				})
				.onFailure()
				.recoverWithItem(List.of());

		return Uni.combine()
				.all()
				.unis(countUni, recordsUni)
				.asTuple()
				.onItem()
				.transform(t -> new SearchBatch(target.name(), t.getItem1(), t.getItem2()))
				.toMulti();
	}

	protected final QueryBuilder<Query<?>, SqlQuerySpec, SqlConfigMapping.Backend> getQueryBuilder(Query<?> query) {
		for (QueryBuilder<? extends Query<?>, SqlQuerySpec, SqlConfigMapping.Backend> queryBuilder : queryBuilders) {
			Log.debugf("testing %s", queryBuilder.getClass().getSimpleName());
			if (query.getClass().isAssignableFrom(queryBuilder.fromClass())) {
				return (QueryBuilder<Query<?>, SqlQuerySpec, SqlConfigMapping.Backend>) queryBuilder;
			}
		}
		// not found!
		return null;
	}

	protected final DataView<RowSet<? extends Row>, SqlConfigMapping.Backend> getDataView() {
		if (dataViews.isResolvable() && dataViews.stream().findFirst().isPresent()) {
			return dataViews.stream().findFirst().get();
		}
		return null;
	}

	private Tuple appendPaging(Tuple baseParams, int limit, int offset) {
		Tuple copy = Tuple.tuple();
		for (int i = 0; i < baseParams.size(); i++) {
			copy.addValue(baseParams.getValue(i));
		}
		return copy.addInteger(limit).addInteger(offset);
	}

	private Long getCount(RowSet<? extends Row> rows) {
		// rows -> rows.stream().iterator().hasNext()
		//						? rows.stream().iterator().next().getLong(0)
		//						: 0L
		LOG.debugf("count rows: %s", rows.size());
		for (var row : rows) {
			LOG.debugf("row class %s of size %s", row.getClass().getName(), row.size());
			LOG.debugf("value here %s", row.get(Long.class, 0));
			if (row.size() > 0) {
				return row.get(Long.class, 0);
			}
		}
		return 0L;
	}
}
