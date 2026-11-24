package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.qualifier.Empty;
import de.ulbms.scdh.search.sru.query.Query;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;

/**
 * This serves as a base for the {@link SearchRetrieve} providing it with basic methods for building the response.
 * But it is also a managed bean own its own and provides the {@link SearchRetrieveEmpty#emptyResult(Query)} for
 * constructing a response with an empty result, e.g. for fatal errors with diagnostics only.
 */
@Empty
@ApplicationScoped
public class SearchRetrieveEmpty {

	@Inject
	Configuration.SRU sruConfig;

	ObjectFactory responseFactory = new ObjectFactory();

	protected Uni<JAXBElement<SearchRetrieveResponseDefinition>> emptyResult(Query<?> query) {
		return Uni.createFrom().item(createResponse()).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}

	public SearchRetrieveResponseDefinition createResponse() {
		SearchRetrieveResponseDefinition responseDefinition = responseFactory.createSearchRetrieveResponseDefinition();
		responseDefinition.setVersion(sruConfig.version());
		return responseDefinition;
	}
}
