package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.qualifier.Empty;
import de.ulbms.scdh.search.sru.query.Query;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.xml.bind.JAXBElement;

/**
 * This serves as a base for the {@link SearchRetrieve} providing it with basic methods for building the response.
 * But it is also a managed bean own its own and provides the {@link SearchRetrieveEmpty#emptyResult(Query,String)} for
 * constructing a response with an empty result, e.g. for fatal errors with diagnostics only.
 */
@Empty
@ApplicationScoped
public class SearchRetrieveEmpty {

	ObjectFactory responseFactory = new ObjectFactory();

	protected Uni<JAXBElement<SearchRetrieveResponseDefinition>> emptyResult(Query<?> query, String version) {
		return Uni.createFrom().item(createResponse(version)).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}

	public SearchRetrieveResponseDefinition createResponse(String version) {
		SearchRetrieveResponseDefinition responseDefinition = responseFactory.createSearchRetrieveResponseDefinition();
		responseDefinition.setVersion(version);
		return responseDefinition;
	}
}
