package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.operations.SearchRetrieve;
import de.ulbms.scdh.search.sru.operations.SearchRetrieveBase;
import de.ulbms.scdh.search.sru.qualifier.Empty;
import de.ulbms.scdh.search.sru.query.QueryParser;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Request;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * This bean implements the SRU/FCS endpoint.
 */
@Path("/fcs")
@ApplicationScoped
public class Endpoint {

	private static final Logger LOG = Logger.getLogger(Endpoint.class);

	@Inject
	Explain explain;

	@Inject
	@All
	List<SearchRetrieve<?>> capabilities;

	@Empty
	@Inject
	SearchRetrieveBase emtpySearchRetrieve;

	@Inject
	@All
	List<QueryParser<?>> queryParsers;

	@Inject
	Request request;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	ObjectFactory responseFactory = new ObjectFactory();

	// still a bit sloppy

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
			LOG.debugf(
					"searchRetrieve operation with queryType %s: testing %s query parsers and %s capabilities",
					queryType, queryParsers.size(), capabilities.size());
			for (var parser : queryParsers) {
				if (queryType.equals(parser.getQueryType())) {
					var parsedQuery = parser.parse(version, query);
					for (SearchRetrieve<?> searchRetrieve : capabilities) {
						if (searchRetrieve.getCapability().isAssignableFrom(parsedQuery.getClass())) {
							return searchRetrieve
									.searchCollect(
											// self-cast required due to capture Query<?>
											parsedQuery.getClass().cast(parsedQuery),
											version,
											startRecord,
											maximumRecords)
									.map(RestResponse::ok);
						}
					}
					LOG.debugf("no capability related to queryType %s", queryType);
					DiagnosticComplexType diag = new DiagnosticComplexType();
					diag.setUri(SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE);
					diag.setDetails("queryType");
					diag.setMessage("no capability related to query type '" + queryType + "'");
					diagnosticContext.add(diag);
				}
			}
			LOG.debugf("unknown queryType %s", queryType);
			DiagnosticComplexType diag = new DiagnosticComplexType();
			diag.setUri(SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE);
			diag.setDetails("queryType");
			diag.setMessage("no parser for query type '" + queryType + "'");
			diagnosticContext.add(diag);
			return Uni.createFrom()
					.item(emtpySearchRetrieve.createResponse())
					.map(r -> responseFactory.createSearchRetrieveResponse(r))
					.map(RestResponse::ok);
		}
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(SRUConstants.SRU_UNSUPPORTED_OPERATION);
		diag.setMessage("unsupported operation '" + operation + "'");
		diagnosticContext.add(diag);
		return Uni.createFrom()
				.item(emtpySearchRetrieve.createResponse())
				.map(r -> responseFactory.createSearchRetrieveResponse(r))
				.map(RestResponse::ok);
	}
}
