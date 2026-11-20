package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.eclipse.microprofile.context.ManagedExecutor;

@ApplicationScoped
public class SolrSearchRetrieve implements SearchRetrieveProvider {

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	@Inject
	SolrClientRegistry clients;

	/**
	 * A hook for managing which Solr targets will be requested.
	 */
	protected List<SolrClientRegistry.ResourceTarget> filterTargets() {
		return clients.getEndpointDescriptionSources();
	}

	@Override
	public final Multi<SearchBatch> asyncBasicSearch(CQLQueryParser.CQLQuery query) {
		return Multi.createFrom()
				.iterable(filterTargets())
				// run all search requests in parallel, each in its own async Uni pipeline, which emits a Multi with
				// 1 item or zero items on failure. transformToMultiAndMerge merges them, i.e. flattens the item list.
				.onItem()
				.transformToMultiAndMerge(t -> executeSingle(query, t));
	}

	private Multi<SearchBatch> executeSingle(CQLQueryParser.CQLQuery query, SolrClientRegistry.ResourceTarget target) {
		QueryRequest request = new QueryRequest(toSolr(query, target.config()));

		return Uni.createFrom()
				.completionStage(() ->
						target.client().requestAsync(request, target.config().name()))
				// hand thread control back to Quarkus (Solr is managing its own)
				.emitOn(managedExecutor)
				// read response and transform result
				.map(QueryResponse::new)
				.map(r -> transformResponse(r, target.config()))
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

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected SearchBatch transformResponse(QueryResponse response, SolrConfigMapping.Collection collection) {
		// TODO
		return new SearchBatch("", 0, List.of());
	}

	protected SolrQuery toSolr(CQLQueryParser.CQLQuery cql, SolrConfigMapping.Collection collection) {
		// TODO
		return new SolrQuery("q=*:*");
	}
}
