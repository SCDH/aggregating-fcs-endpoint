package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element.
 * It makes the response returned for requests with <code>?x-fcs-endpoint-description=true</code>.
 */
@RequestScoped
public class Explain extends de.ulbms.scdh.search.sru.operations.Explain {

	ObjectFactory responseObjectFactory = new ObjectFactory();

	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync(Request request, boolean fcsDescription) {
		return Uni.createFrom()
				.item(createExplainResponse(request))
				.onItem()
				.transform(i -> responseObjectFactory.createExplainResponse(i));
	}
}
