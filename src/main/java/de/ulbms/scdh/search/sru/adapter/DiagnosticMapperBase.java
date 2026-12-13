package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.ResourceBackendMap;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheName;
import io.quarkus.cache.CaffeineCache;
import io.quarkus.cache.DefaultCacheKey;
import jakarta.inject.Inject;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jboss.logging.Logger;

/**
 * The {@link DiagnosticMapperBase} maps Solr exceptions to SRU diagnostics.
 */
public abstract class DiagnosticMapperBase {

	private static final Logger LOG = Logger.getLogger(DiagnosticMapperBase.class);

	final Explain explainOperation; // TODO: no import from fcs!

	@Inject
	@CacheName(Explain.EXPLAIN_CACHE_KEY)
	Cache cache;

	@Inject
	protected DiagnosticMapperBase(Explain explainOperation) {
		this.explainOperation = explainOperation;
	}

	/**
	 * Returns the top-level resources for the given backend.
	 * @param backend - the backend name/identifier
	 * @return - a list of PIDs of the backend's top-level resources
	 */
	protected Optional<List<String>> getTopLevelResources(String backend) {
		var resourceBackendMap = getCachedResourceBackendMap();
		if (resourceBackendMap.isEmpty()) {
			LOG.errorf("no cached explain record available for diagnostics. Failure on backend %s", backend);
			return Optional.empty();
		}
		if (!resourceBackendMap.get().topLevelResourcesByBackend().containsKey(backend)) {
			LOG.errorf("no explain record for backend '%s' available for diagnostics");
			return Optional.empty();
		}
		return Optional.of(resourceBackendMap.get().topLevelResourcesByBackend().get(backend));
	}

	/**
	 * Returns cached {@link ResourceBackendMap} without latency if present in cache.
	 */
	protected Optional<? extends ResourceBackendMap<?>> getCachedResourceBackendMap() {
		CompletableFuture<? extends ResourceBackendMap<?>> future =
				cache.as(CaffeineCache.class).getIfPresent(new DefaultCacheKey(Explain.EXPLAIN_CACHE_KEY));
		if (future != null && future.isDone() && !future.isCompletedExceptionally()) {
			return Optional.ofNullable(future.join());
		}
		return Optional.empty();
	}

	protected Throwable unwrap(Throwable throwable) {
		Throwable current = throwable;
		while ((current instanceof CompletionException || current instanceof ExecutionException)
				&& current.getCause() != null) {
			current = current.getCause();
		}
		return current;
	}

	protected boolean isTimeoutOrConnectIssue(Throwable t) {
		return t instanceof TimeoutException || t instanceof SocketTimeoutException || t instanceof ConnectException;
	}

	/**
	 * Builds a diagnostic for every top-level resource in the backend.<p/>
	 *
	 * This tries to get top-level resources from the explain cache. If no information about the resources in the
	 * backend are available, a {@link SRUConstants#SRU_RECORD_TEMPORARILY_UNAVAILABLE} diagnostic without details
	 * information is built.
	 *
	 * @param uri - the diagnostic code URI
	 * @param backend - the backend to get the top-level resources from
	 * @param message - the diagnostic message
	 */
	protected List<DiagnosticComplexType> buildDiagnosticForTopLevelResources(
			String uri, String backend, String message) {
		var resources = getTopLevelResources(backend);
		if (resources.isEmpty()) {
			return List.of(buildDiagnostic(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					null,
					"Failed backend " + backend + ": " + message));
		}
		return resources.get().stream()
				.map(pid -> buildDiagnostic(uri, pid, message))
				.toList();
	}

	/**
	 * Builds a single diagnostic.
	 * @param uri - the diagnostic code URI
	 * @param details - the details, or <code>null</code> for no details
	 * @param message - the message
	 */
	protected DiagnosticComplexType buildDiagnostic(String uri, String details, String message) {
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(uri);
		diag.setDetails(details);
		diag.setMessage(message);
		return diag;
	}
}
