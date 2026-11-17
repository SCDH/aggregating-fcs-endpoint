package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;

@RequestScoped
public class SearchRetrieve extends de.ulbms.scdh.search.sru.operations.SearchRetrieve {

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> asyncSearchRetrieve(
			Request request, String query, String queryType) {
		return Uni.createFrom().item(super.createResponse()).map(r -> responseFactory.createSearchRetrieveResponse(r));
	}
}
