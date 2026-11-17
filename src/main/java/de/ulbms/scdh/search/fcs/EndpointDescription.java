package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.sru.config.SRU;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element.
 * It makes the response returned for requests with <code>?x-fcs-endpoint-description=true</code>.
 */
@RequestScoped
public class EndpointDescription {

	@Inject
	protected RecordDefinition recordDefinition;

	@Inject
	SRU sru;

	ObjectFactory objectFactory = new ObjectFactory();

	/**
	 * This actually makes and returns the <code>sruResponse:explainResponse</code> element.
	 * @param request - The client (FCS aggregator) request
	 * @return The complete SRU explain response ready for marshaling to XML.
	 */
	public JAXBElement<ExplainResponseDefinition> doGet(Request request) {
		ExplainResponseDefinition response = new ExplainResponseDefinition();
		response.setVersion(sru.version());
		response.setRecord(recordDefinition);
		return objectFactory.createExplainResponse(response);
	}
}
