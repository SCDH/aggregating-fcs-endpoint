package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;

@RequestScoped
public class SearchRetrieve extends de.ulbms.scdh.search.sru.operations.SearchRetrieve {

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> asyncSearchRetrieve(
			Request request, String rawQuery, String queryType, String version) {

		Query<?> query = parse(queryType, version, rawQuery);

		return Uni.createFrom().item(super.createResponse()).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}
}
