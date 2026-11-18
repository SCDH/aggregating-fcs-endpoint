package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.request.QueryRequest;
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
	HttpSolrClient client;

	public Uni<List<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query, String resourceId) {
		return Uni.createFrom()
				.completionStage(client.requestAsync(toSolr(query, resourceId)))
				.emitOn(managedExecutor) // subsequent steps in thread managed by Quarkus
				.map(QueryResponse::new)
				.map(this::transformResponse)
				.onFailure()
				.recoverWithItem(e -> {
					// these are non-fatal issues, they make it to the diagnostics
					diagnosticContext.add(diagnosticMapper.map(resourceId, e));
					return List.of();
				});
	}

	protected QueryRequest toSolr(CQLQueryParser.CQLQuery query, String resourceId) {
		// TODO
		return new QueryRequest();
	}

	protected List<ResourceType> transformResponse(QueryResponse response) {
		// TODO
		return List.of();
	}
}
