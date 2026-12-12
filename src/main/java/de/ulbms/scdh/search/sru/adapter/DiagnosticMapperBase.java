package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.ResourceBackendMap;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheName;
import io.quarkus.cache.CaffeineCache;
import io.quarkus.cache.DefaultCacheKey;
import jakarta.inject.Inject;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * The {@link DiagnosticMapperBase} maps Solr exceptions to SRU diagnostics.
 */
public abstract class DiagnosticMapperBase {

	final Explain explainOperation; // TODO: no import from fcs!

	@Inject
	@CacheName(Explain.EXPLAIN_CACHE_KEY)
	Cache cache;

	@Inject
	protected DiagnosticMapperBase(Explain explainOperation) {
		this.explainOperation = explainOperation;
	}

	/**
	 * Returns cached {@link ResourceBackendMap} without latency if present in cache.
	 */
	public Optional<? extends ResourceBackendMap<?>> getCachedResourceBackendMap() {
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

	protected DiagnosticComplexType buildDiagnostic(String uri, String details, String message) {
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(uri);
		diag.setDetails(details);
		diag.setMessage(message);
		return diag;
	}
}
