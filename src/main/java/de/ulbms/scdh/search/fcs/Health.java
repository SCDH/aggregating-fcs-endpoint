package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import io.quarkus.cache.CacheInvalidate;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * The <code>/health</code> endpoint offers insights into the service's state.
 */
@Path("/health")
@ApplicationScoped
public class Health {

	private final Explain explainOperation;

	@Inject
	public Health(Explain explainOperation) {
		this.explainOperation = explainOperation;
	}

	/**
	 * <code>/health/backends</code> shows all backends and their resources as cached by the service.
	 */
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@Path("backends")
	public Uni<RestResponse<ResourceBackendMapping>> backends() {
		return explainOperation.getBackendMap().map(RestResponse::ok);
	}

	/**
	 * Clears the cached backend data.
	 */
	@GET
	@Path("backends/invalidate")
	@CacheInvalidate(cacheName = "fcs-endpoint-descriptions")
	public RestResponse<?> backendsInvalidate() {
		return RestResponse.ok();
	}
}
