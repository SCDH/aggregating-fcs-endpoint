package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.vertx.mutiny.sqlclient.Row;
import io.vertx.mutiny.sqlclient.RowSet;
import io.vertx.mutiny.sqlclient.Tuple;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeoutException;
import org.jboss.logging.Logger;

/**
 * The {@link SqlSearchRetrieveAdapter} fires requests to all configured SQL data sources in parallel and merges their
 * responses back together again.
 */
// @IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
// @ApplicationScoped
public class SqlSearchRetrieveAdapter implements SearchRetrieveAdapter {

	private static final Logger LOG = Logger.getLogger(SqlSearchRetrieveAdapter.class);

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SqlBackendRegistry backendRegistry;

	@Inject
	Instance<QueryBuilder<? extends Query<?>, SqlQuerySpec, SqlConfigMapping.Backend>> queryBuilders;

	@Inject
	Instance<DataView<RowSet<? extends Row>, SqlConfigMapping.Backend>> dataViews;

	@Inject
	SqlDiagnosticMapper diagnosticMapper;

	/**
	 * A hook for managing which backends to query.
	 */
	protected Uni<List<SqlBackendRegistry.SqlTarget>> filterBackends() {
		return Uni.createFrom().item(backendRegistry.getAll());
	}

	@Override
	public Multi<SearchBatch> searchRetrieve(Query<?> query, int startRecord, int maximumRecords) {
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
		return filterBackends()
				.onItem()
				.transformToMulti(list -> Multi.createFrom().iterable(list))
				.onItem()
				.transformToMultiAndMerge(
						target -> executeSingle(query, target, queryBuilder, startRecord, maximumRecords));
	}

	protected Multi<SearchBatch> executeSingle(
			Query<?> query,
			SqlBackendRegistry.SqlTarget target,
			QueryBuilder<Query<?>, SqlQuerySpec, SqlConfigMapping.Backend> queryBuilder,
			int startRecord,
			int maximumRecords) {
		SqlQuerySpec spec = queryBuilder.build(query, target.config(), startRecord, maximumRecords);
		String staticWhere = "";
		if (target.config().basicSearch().where().isPresent()
				&& !target.config().basicSearch().where().get().isBlank()) {
			staticWhere = " AND " + target.config().basicSearch().where().get();
		}
		String countSql = target.config().basicSearch().cte().orElse("")
				+ " SELECT COUNT(*) FROM "
				+ target.config().basicSearch().table() + " WHERE " + spec.whereClause() + staticWhere + ";";
		LOG.debugf("SQL for count query in %s datasource: %s", target.name(), countSql);
		Uni<Long> countUni = target.backend()
				.query(countSql)
				.execute()
				.onItem()
				.transform(this::getCount)
				.onFailure()
				.invoke(e -> {
					diagnosticContext.addAll(diagnosticMapper.map(target.name(), e));
				})
				.onFailure()
				.recoverWithItem(0L);

		String recordSql = target.config().basicSearch().cte().orElse("")
				+ " SELECT " + target.config().basicSearch().select() + " FROM "
				+ target.config().basicSearch().table()
				+ " WHERE " + spec.whereClause() + staticWhere
				// SQL is 0-indexed, thus decrement startRecord
				+ " LIMIT " + maximumRecords + " OFFSET " + (startRecord - 1) + " ;";
		LOG.debugf("SQL for record query in %s datasource: %s", target.name(), recordSql);
		Uni<List<RecordDefinition>> recordsUni = target.backend()
				.query(recordSql)
				.execute()
				.ifNoItem()
				.after(Duration.ofMillis(target.config().timeout()))
				.failWith(TimeoutException::new)
				.onItem()
				.transform(rows -> Objects.requireNonNull(getDataView()).toXml(rows, target.config(), query))
				.onFailure()
				.invoke(e -> diagnosticContext.addAll(diagnosticMapper.map(target.name(), e)))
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

	/**
	 * Transforms the SQL response of the count query to a long integer.
	 */
	private Long getCount(RowSet<? extends Row> rows) {
		for (var row : rows) {
			if (row.size() > 0) {
				return row.get(Long.class, 0);
			}
		}
		return 0L;
	}
}
