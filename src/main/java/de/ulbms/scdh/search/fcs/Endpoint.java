package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.fcs.operations.SearchRetrieve;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Request;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * This bean implements the SRU/FCS endpoint.
 */
@Path("/fcs")
public class Endpoint {

	@Inject
	Explain explain;

	@Inject
	SearchRetrieve searchRetrieve;

	@Inject
	Request request;

	@GET
	public Uni<RestResponse<?>> get(
			@QueryParam("operation") String operation,
			@QueryParam("version") @DefaultValue("2.0") String version,
			@QueryParam("query") String query,
			@QueryParam("queryType") String queryType,
			@QueryParam("startRecord") @DefaultValue("1") int startRecord,
			@QueryParam("maximumRecords") @DefaultValue("10") int maximumRecords,
			@QueryParam("x-fcs-endpoint-description") @DefaultValue("false") boolean fcsDescription) {
		if ("explain".equals(operation)) {
			return explain.explainAsync(request, fcsDescription).map(RestResponse::ok)
			// TODO: SRU diagnostics
			//					.onFailure(IllegalArgumentException.class)
			//					.recoverWithItem(err -> { return (RestResponse<?>)
			// RestResponse.status(RestResponse.Status.BAD_REQUEST, diagnostic); })
			;
		}
		if ("searchRetrieve".equals(operation)) {
			return searchRetrieve
					.searchCollect(query, queryType, version, startRecord, maximumRecords)
					.map(RestResponse::ok);
		}
		return Uni.createFrom().failure(BadRequestException::new);
	}
}
