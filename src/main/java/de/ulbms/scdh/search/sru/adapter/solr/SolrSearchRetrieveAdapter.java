package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import de.ulbms.scdh.search.sru.query.Query;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.eclipse.microprofile.context.ManagedExecutor;

/**
 * The {@link SolrSearchRetrieveAdapter} is the workhorse for 1. translating and 2. distributing an FCS searchRetrieve
 * request to the configured Solr instances and collections, then 3. receiving their responses and translating them
 * to a dataview (representation), and finally 4. sending the resulting {@link SearchBatch}s back to the calling
 * {@link de.ulbms.scdh.search.sru.operations.SearchRetrieve} operation bean.<p/>
 *
 * For concrete operations this bean needs a {@link QueryBuilder} for translating the SRU request into the backend
 * language and a {@link DataView} for translating the backends response to an SRU response. The bean manager injects
 * these dependencies.
 */
// @ApplicationScoped
public class SolrSearchRetrieveAdapter implements SearchRetrieveAdapter {

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	@Inject
	SolrClientRegistry clients;

	@Inject
	@All
	protected List<DataView<QueryResponse, SolrConfigMapping.Collection>> dataViews;

	@Inject
	@All
	List<QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection>> queryBuilders;

	/**
	 * A hook for managing which Solr targets will be requested.
	 */
	protected Uni<List<SolrClientRegistry.ResourceTarget>> filterTargets() {
		return Uni.createFrom().item(clients.getEndpointDescriptionSources());
	}

	@Override
	public final Multi<SearchBatch> searchRetrieve(Query<?> query, int startRecord, int maximumRecords) {
		// get dataview
		DataView<QueryResponse, SolrConfigMapping.Collection> dataView = getDataView();
		if (dataView == null) {
			// no data view -> no resulting search batch; diagnostics are added in getDataView()
			return Multi.createFrom().empty();
		}
		// get query builder
		QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder = getQueryBuilder(query);
		if (queryBuilder == null) {
			return Multi.createFrom().empty();
			// diags are added in getQueryBuilder
		}
		// file requests to all backends in parallel
		return filterTargets()
				.onItem()
				.transformToMulti(list -> Multi.createFrom().iterable(list))
				// run all search requests in parallel, each in its own async Uni pipeline, which emits a Multi with
				// 1 item or zero items on failure. transformToMultiAndMerge merges them, i.e. flattens the item list.
				.onItem()
				.transformToMultiAndMerge(t -> executeSingle(
						query,
						(QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection>) queryBuilder,
						dataView,
						t,
						startRecord,
						maximumRecords));
	}

	private Multi<SearchBatch> executeSingle(
			Query<?> query,
			QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder,
			DataView<QueryResponse, SolrConfigMapping.Collection> dataView,
			SolrClientRegistry.ResourceTarget target,
			int startRecord,
			int maximumRecords) {

		// make query for the specific backend
		QueryRequest request =
				new QueryRequest(queryBuilder.build(query, target.config(), startRecord, maximumRecords));

		// fire request and transform result asynchronously
		return Uni.createFrom()
				.completionStage(() ->
						target.backend().requestAsync(request, target.config().name()))
				// hand thread control back to Quarkus (Solr is managing its own)
				.emitOn(managedExecutor)
				// read response and transform result
				.ifNoItem()
				.after(Duration.ofMillis(target.config().timeout()))
				.failWith(TimeoutException::new)
				.map(QueryResponse::new)
				.map(r -> dataView.toBatch(r, target.config(), query))
				// to Multi for the sake of error handling: on error: zero items, no error: 1 item
				.toMulti()
				// diagnostics as side on failure
				.onFailure()
				.invoke(e -> {
					target.config().resources().forEach(resourceId -> {
						diagnosticContext.add(diagnosticMapper.map(resourceId, e));
					});
				})
				// stop propagating failures
				.onFailure()
				.recoverWithCompletion();
	}

	protected DataView<QueryResponse, SolrConfigMapping.Collection> getDataView() {
		if (!dataViews.isEmpty()) {
			return dataViews.getFirst();
		}
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diagnosticContext.add(diag);
		return null;
	}

	protected QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection> getQueryBuilder(Query<?> query) {
		for (QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder : queryBuilders) {
			if (query.getClass().isAssignableFrom(queryBuilder.fromClass())) {
				return (QueryBuilder<Query<?>, SolrQuery, SolrConfigMapping.Collection>) queryBuilder;
			}
		}
		// not found! add diags TODO
		return null;
	}
}
