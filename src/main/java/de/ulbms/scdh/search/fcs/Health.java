package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.adapter.Backend;
import de.ulbms.scdh.search.sru.adapter.BackendRegistry;
import io.quarkus.cache.CacheInvalidate;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * The <code>/health</code> endpoint offers insights into the service's state.
 */
@Path("/health")
@ApplicationScoped
public class Health {

	private final Explain explainOperation;
	private final Instance<BackendRegistry<?, ?, ?>> backendRegistries;

	@Inject
	public Health(Explain explainOperation, Instance<BackendRegistry<?, ?, ?>> backendRegistries) {
		this.explainOperation = explainOperation;
		this.backendRegistries = backendRegistries;
	}

	/**
	 * <code>/health/backends</code> shows all backends and their resources as cached by the service.
	 */
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@Path("backends/resources")
	public Uni<RestResponse<ResourceBackendMapping>> backendsByResources() {
		return explainOperation.getBackendMap().map(RestResponse::ok);
	}

	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@Path("backends")
	public RestResponse<List<Map<String, ?>>> backends() {
		return RestResponse.ok(backendRegistries.stream()
				.map(BackendRegistry::getAll)
				.flatMap(List::stream)
				.map(t -> (Backend<?, ?>) t)
				.map(t -> Map.of(
						"type", t.type(), "name", t.name()
						// , "config", t.config() // not serializable
						))
				.collect(Collectors.toList()));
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
