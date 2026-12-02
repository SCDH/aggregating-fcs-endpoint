package de.ulbms.scdh.search.fcs;

import static de.ulbms.scdh.search.fcs.ServerInfoProvider.SERVER_DATABASE;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.operations.SearchRetrieveEmpty;
import de.ulbms.scdh.search.sru.qualifier.Empty;
import de.ulbms.scdh.search.sru.query.QueryParser;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;
import java.util.Set;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * This bean implements the SRU/FCS endpoint.
 */
@Path("/")
@ApplicationScoped
public class Endpoint {

	public static final Set<String> SUPPORTED_VERSIONS = Set.of("1.2", "2.0");

	public static final String DEFAULT_VERSION = "2.0";

	private static final Logger LOG = Logger.getLogger(Endpoint.class);

	@Inject
	Explain explain;

	@Empty
	@Inject
	SearchRetrieveEmpty emtpySearchRetrieve;

	@Inject
	@All
	List<QueryParser<?>> queryParsers;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	UriInfo uriInfo;

	ObjectFactory responseFactory = new ObjectFactory();

	/**
	 * According to SRU 2.0, the server MUST provide its explain record at the base URL:
	 *
	 * <blockquote>
	 *     Every SRU server provides an associated Explain record.
	 *     The standard requires that this record be retrievable as the response of an HTTP GET at the base URL for SRU server.
	 *     The Explain record for a serve may be obtained from other sources as well.
	 *     An SRU client may retrieve this record which provides information about the server’s capabilities.
	 *     The client may use the information in the Explain record to self-configure and provide an appropriate interface to the user.
	 * </blockquote>
	 * @see <a href="https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part3-sru2.0/searchRetrieve-v1.0-os-part3-sru2.0.html#_Toc324162431">SRU 2.0 specs</a>
	 */
	@GET
	@Produces(MediaType.APPLICATION_XML)
	public Uni<RestResponse<?>> explain(
			@QueryParam("x-fcs-endpoint-description") @DefaultValue("false") boolean fcsDescription) {
		return explain.explainAsync(fcsDescription, DEFAULT_VERSION).map(RestResponse::ok);
	}

	/**
	 * The endpoint is at <code>/fcs</code>, see {@link de.ulbms.scdh.search.fcs.ServerInfoProvider#SERVER_DATABASE}.<p/>
	 *
	 * Please note, that there are parameters, that are processed here. They needn't be passed around in a Quarkus app,
	 * since it is always possible to get them e.g. a {@link UriInfo} injection. <code>x-fcs-context</code> is an
	 * example.
	 *
	 * @param operation - see SRU specs
	 * @param version - see SRU specs
	 * @param query - see SRU specs
	 * @param queryType - see SRU specs
	 * @param startRecord - see SRU specs
	 * @param maximumRecords - see SRU specs
	 * @param fcsDescription - see FCS specs
	 */
	@Path(SERVER_DATABASE)
	@GET
	@Produces(MediaType.APPLICATION_XML)
	public Uni<RestResponse<?>> get(
			@QueryParam("operation") @DefaultValue("searchRetrieve") String operation,
			@QueryParam("version") @DefaultValue(DEFAULT_VERSION) String version,
			@QueryParam("query") String query,
			@QueryParam("queryType") @DefaultValue("cql") String queryType,
			@QueryParam("startRecord") @DefaultValue("1") int startRecord,
			@QueryParam("maximumRecords") @DefaultValue("100") int maximumRecords,
			@QueryParam("x-fcs-endpoint-description") @DefaultValue("false") boolean fcsDescription) {
		// still a bit sloppy
		if ("explain".equals(operation)) {
			if (!SUPPORTED_VERSIONS.contains(version)) {
				// must this be fatal?
				diagnosticContext.add(SRUConstants.SRU_UNSUPPORTED_VERSION, "2.0", "Unsupported version");
				version = DEFAULT_VERSION;
			}
			return explain.explainAsync(fcsDescription, version).map(RestResponse::ok);
		}
		if ("searchRetrieve".equals(operation)) {
			if (!SUPPORTED_VERSIONS.contains(version)) {
				// must this be fatal?
				diagnosticContext.add(SRUConstants.SRU_UNSUPPORTED_VERSION, "2.0", "Unsupported version");
				version = DEFAULT_VERSION;
			}
			if (!"2.0".equals(version) && uriInfo.getQueryParameters().containsKey("queryType")) {
				diagnosticContext.add(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER,
						"queryType",
						"queryType parameter is not supported in the requested SRU version");
				return Uni.createFrom()
						.item(emtpySearchRetrieve.createResponse(version))
						.map(r -> responseFactory.createSearchRetrieveResponse(r))
						.map(RestResponse::ok);
			}
			if (startRecord <= 0) {
				diagnosticContext.add(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE,
						"startRecord",
						"startRecord is a positive integer, optional, and its default if omitted is 1. Given: "
								+ startRecord);
				return Uni.createFrom()
						.item(emtpySearchRetrieve.createResponse(version))
						.map(r -> responseFactory.createSearchRetrieveResponse(r))
						.map(RestResponse::ok);
			}
			if (query == null || query.isBlank()) {
				diagnosticContext.add(
						SRUConstants.SRU_MANDATORY_PARAMETER_NOT_SUPPLIED,
						"query",
						"parameter 'query' is mandatory for the 'searchRetrieve' operation");
				return Uni.createFrom()
						.item(emtpySearchRetrieve.createResponse(version))
						.map(r -> responseFactory.createSearchRetrieveResponse(r))
						.map(RestResponse::ok);
			}
			LOG.debugf(
					"searchRetrieve operation with queryType %s: testing %s query parsers",
					queryType, queryParsers.size());
			for (var parser : queryParsers) {
				if (queryType.equals(parser.getQueryType())) {
					var parsedQuery = parser.parse(version, query);
					return parsedQuery
							.getHandler()
							.searchCollect(parsedQuery, version, startRecord, maximumRecords)
							.map(RestResponse::ok);
				}
			}
			LOG.debugf("unknown queryType %s", queryType);
			diagnosticContext.add(
					SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE,
					"queryType",
					"no parser for query type '" + queryType + "'");
			return Uni.createFrom()
					.item(emtpySearchRetrieve.createResponse(version))
					.map(r -> responseFactory.createSearchRetrieveResponse(r))
					.map(RestResponse::ok);
		}

		// operation not supported
		diagnosticContext.add(SRUConstants.SRU_UNSUPPORTED_OPERATION, "unsupported operation '" + operation + "'");
		// which response type?
		return Uni.createFrom()
				.item(emtpySearchRetrieve.createResponse(version))
				.map(r -> responseFactory.createSearchRetrieveResponse(r))
				.map(RestResponse::ok);
	}
}
