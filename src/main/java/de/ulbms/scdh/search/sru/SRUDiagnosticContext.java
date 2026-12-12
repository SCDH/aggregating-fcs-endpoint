package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import jakarta.enterprise.context.RequestScoped;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The {@link SRUDiagnosticContext} is a request scoped bean for collecting diagnostics on non-fatal errors.<p/>
 *
 * For adding diagnostics, simply inject this bean into a request-scoped operational bean and use
 * {@link SRUDiagnosticContext#add(DiagnosticComplexType)} to add a new diagnosis. All diagnostics
 * collected this way, will be added automatically to the final response
 * by the {@link SRUDiagnosticWriterInterceptor}.<p/>
 *
 * Be careful with client libraries that manage their own thread pool, like SolrJ. Use
 * <code>.onItem(managedExecutor)</code> right after the {@link java.util.concurrent.CompletableFuture} is done
 * to execute following <code>Uni.map</code> etc. operations in the Quarkus thread again
 *
 * @see <a href="https://quarkus.io/guides/context-propagation/">Context Propagation in Quarkus</a>
 * @see <a href="https://smallrye.io/smallrye-mutiny/latest/guides/emit-on-vs-run-subscription-on/">Mutiny's <code>emitOn</code></a>
 */
@RequestScoped
public class SRUDiagnosticContext {

	private final List<DiagnosticComplexType> diagnostics = new CopyOnWriteArrayList<>();

	/**
	 * Add a new diagnosis to the SRU diagnostics context for the current request.
	 * @param diagnostic - the diagnosis in a {@link DiagnosticComplexType} JAXB object
	 */
	public void add(DiagnosticComplexType diagnostic) {
		if (diagnostic != null) {
			diagnostics.add(diagnostic);
		}
	}

	/**
	 * Add all diagnosis to the SRU diagnostics context for the current request.
	 * @param diagnostic - the diagnosis as a list of {@link DiagnosticComplexType} JAXB objects
	 */
	public void addAll(List<DiagnosticComplexType> diagnostic) {
		diagnostics.addAll(diagnostic);
	}

	/**
	 * Adds a new diagnosis to the SRU diagnostics context for the current request.
	 * @param uri - the diagnostics' URI
	 * @param details - the diagnostics' details
	 * @param message - the diagnostics' message
	 */
	public void add(String uri, String details, String message) {
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(uri);
		diag.setDetails(details);
		diag.setMessage(message);
		diagnostics.add(diag);
	}

	/**
	 * Adds a new diagnosis to the SRU diagnostics context for the current request. Use this, if details are left
	 * emtpy for the diagnosis.
	 * @param uri - the diagnostics' URI
	 * @param message - the diagnostics' message
	 */
	public void add(String uri, String message) {
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(uri);
		diag.setMessage(message);
		diagnostics.add(diag);
	}

	/**
	 * Returns an unmodifiable copy of the current list of diagnosis for the request.
	 */
	public List<DiagnosticComplexType> getDiagnostics() {
		return List.copyOf(diagnostics);
	}

	/**
	 * Returns <code>true</code> if there were diagnosis added for the current request.
	 */
	public boolean hasDiagnostics() {
		return !diagnostics.isEmpty();
	}
}
