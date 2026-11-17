package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Request;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/fcs")
public class Endpoint {

	@Inject
	Explain explain;

	@Inject
	Request request;

	@GET
	public Uni<RestResponse<?>> get(
			@QueryParam("operation") String operation,
			@QueryParam("x-fcs-endpoint-description") @DefaultValue("false") boolean fcsDescription) {
		if ("explain".equals(operation)) {
			return explain.explainAsync(request, fcsDescription).map(RestResponse::ok)
			// TODO: SRU diagnostics
			//					.onFailure(IllegalArgumentException.class)
			//					.recoverWithItem(err -> { return (RestResponse<?>)
			// RestResponse.status(RestResponse.Status.BAD_REQUEST, diagnostic); })
			;
		}
		return Uni.createFrom().failure(BadRequestException::new);
	}
}
