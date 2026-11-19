package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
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

	@Override
	public Multi<SearchBatch<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query) {
		return Multi.createFrom()
				.iterable(clients.getEndpointDescriptionSources())
				// run all search in parallel, each in its own async Uni pipeline
				.onItem()
				.transformToUniAndMerge(t -> executeSingle(query, t));
	}

	private Uni<SearchBatch<ResourceType>> executeSingle(
			CQLQueryParser.CQLQuery query, SolrClientRegistry.ResourceTarget target) {
		QueryRequest request = new QueryRequest(toSolr(query, target.config()));

		return Uni.createFrom()
				.completionStage(() ->
						target.client().requestAsync(request, target.config().name()))
				.emitOn(managedExecutor)
				.map(QueryResponse::new)
				.map(r -> transformResponse(r, target.config()))
				.onFailure()
				.recoverWithItem(e -> {
					target.config().resources().forEach(resourceId -> {
						diagnosticContext.add(diagnosticMapper.map(resourceId, e));
					});
					return new SearchBatch<>("", 0, List.of());
				});
	}

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected SearchBatch<ResourceType> transformResponse(
			QueryResponse response, SolrConfigMapping.Collection collection) {
		// TODO
		return new SearchBatch<>("", 0, List.of());
	}

	protected SolrQuery toSolr(CQLQueryParser.CQLQuery cql, SolrConfigMapping.Collection collection) {
		// TODO
		return new SolrQuery("q=*:*");
	}
}
