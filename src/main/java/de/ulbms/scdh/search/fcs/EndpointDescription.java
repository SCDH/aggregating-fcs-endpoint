package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBContext;

@RequestScoped
public class EndpointDescription {

	@Inject
	JAXBContext jaxbContext;

	public ExplainResponseDefinition doGet(Request request) {
		ExplainResponseDefinition response = new ExplainResponseDefinition();
		return response;
	}
}
