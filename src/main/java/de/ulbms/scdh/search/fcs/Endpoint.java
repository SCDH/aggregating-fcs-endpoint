package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.Response;
import jakarta.xml.bind.JAXBElement;

@Path("/fcs")
public class Endpoint {

	@Inject
	EndpointDescription endpointDescription;

	@Inject
	Request request;

	@GET
	public Response get(@QueryParam("x-fcs-endpoint-description") @DefaultValue("false") boolean description) {
		if (description) {
			JAXBElement<ExplainResponseDefinition> response = endpointDescription.doGet(request);
			return Response.ok(response).build();
		}
		return Response.ok("SRU!").build();
	}
}
