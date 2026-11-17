package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ExtensionDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element if the
 * <code>x-fcs-endpoint-description</code> request parameter is set to <code>true</code>.
 */
@RequestScoped
public class Explain extends de.ulbms.scdh.search.sru.operations.Explain {

	@Inject
	protected EndpointDescriptionProvider endpointDescriptionProvider;

	ObjectFactory responseObjectFactory = new ObjectFactory();

	de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory endpointObFac =
			new de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory();

	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync(Request request, boolean fcsDescription) {
		if (!fcsDescription) {
			return super.explainAsync(request);
		}
		return endpointDescriptionProvider.getAsync().map(desc -> {
			ExplainResponseDefinition explainResponseDefinition = createExplainResponse(request);
			ExtensionDefinition descExt = responseObjectFactory.createExtensionDefinition();
			descExt.getAny().add(desc);
			explainResponseDefinition.setExtraResponseData(descExt);
			return responseObjectFactory.createExplainResponse(explainResponseDefinition);
		});
	}
}
