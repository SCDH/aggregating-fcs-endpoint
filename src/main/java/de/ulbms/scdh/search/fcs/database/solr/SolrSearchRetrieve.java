package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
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

	public Uni<List<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query, String ignored) {

		List<SolrClientRegistry.ResourceTarget> targets = clients.getEndpointDescriptionSources();

		// 1. trigger request to all Solr targets
		List<Uni<List<ResourceType>>> unis = targets.stream()
				.map(target -> {
					QueryRequest request = new QueryRequest(toSolr(query, target.config()));
					return Uni.createFrom()
							.completionStage(() -> target.client()
									.requestAsync(request, target.config().name()))
							.emitOn(managedExecutor)
							.map(QueryResponse::new)
							.map(r -> transformResponse(r, target.config()))
							.onFailure()
							.recoverWithItem(e -> {
								target.config().resources().forEach(resourceId -> {
									diagnosticContext.add(diagnosticMapper.map(resourceId, e));
								});
								return List.of();
							});
				})
				.toList();
		// 2. handle edge cases
		if (unis.isEmpty()) {
			return Uni.createFrom().item(List.of());
		}
		// 3. combine all Unis concurrently and flatten the result
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(result -> (List<ResourceType>) result)
						.flatMap(List::stream)
						.toList());
	}

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected List<ResourceType> transformResponse(QueryResponse response, SolrConfigMapping.Collection collection) {
		// TODO
		return List.of();
	}

	protected SolrQuery toSolr(CQLQueryParser.CQLQuery cql, SolrConfigMapping.Collection collection) {
		// TODO
		return new SolrQuery("q=*:*");
	}
}
