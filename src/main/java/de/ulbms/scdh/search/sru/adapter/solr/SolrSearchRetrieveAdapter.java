package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.eclipse.microprofile.context.ManagedExecutor;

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
	List<DataView<QueryResponse, SolrConfigMapping.Collection>> dataViews;

	@Inject
	UriInfo uriInfo;

	@Inject
	@All
	List<QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection>> queryBuilders;

	/**
	 * A hook for managing which Solr targets will be requested.
	 */
	protected List<SolrClientRegistry.ResourceTarget> filterTargets() {
		return clients.getEndpointDescriptionSources();
	}

	@Override
	public final Multi<SearchBatch> asyncBasicSearch(CQLQueryParser.CQLQuery query) {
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
		return Multi.createFrom()
				.iterable(filterTargets())
				// run all search requests in parallel, each in its own async Uni pipeline, which emits a Multi with
				// 1 item or zero items on failure. transformToMultiAndMerge merges them, i.e. flattens the item list.
				.onItem()
				.transformToMultiAndMerge(t -> executeSingle(query, queryBuilder, dataView, t));
	}

	private Multi<SearchBatch> executeSingle(
			CQLQueryParser.CQLQuery query,
			QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder,
			DataView<QueryResponse, SolrConfigMapping.Collection> dataView,
			SolrClientRegistry.ResourceTarget target) {

		// make query for the specific backend
		QueryRequest request;
		// if (query instanceof Query<?> query1) {
		request = new QueryRequest(queryBuilder.build(query, target.config()));
		// } else {
		// TODO: diags
		//	return Multi.createFrom().empty();
		// }
		// new QueryRequest(new SolrQuery("*:*"));

		// fire request and transform result asynchronously
		return Uni.createFrom()
				.completionStage(() ->
						target.client().requestAsync(request, target.config().name()))
				// hand thread control back to Quarkus (Solr is managing its own)
				.emitOn(managedExecutor)
				// read response and transform result
				.map(QueryResponse::new)
				.map(r -> dataView.toXml(r, target.config()))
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

	protected QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> getQueryBuilder(
			Query<?> query) {
		for (QueryBuilder<? extends Query<?>, SolrQuery, SolrConfigMapping.Collection> queryBuilder : queryBuilders) {
			if (query.getClass().isAssignableFrom(queryBuilder.fromClass())) {
				return queryBuilder;
			}
		}
		// not found! add diags TODO
		return null;
	}
}
