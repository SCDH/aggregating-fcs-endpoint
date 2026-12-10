package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import jakarta.enterprise.context.ApplicationScoped;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * The {@link DiagnosticMapperBase} maps Solr exceptions to SRU diagnostics.
 */
@ApplicationScoped
public abstract class DiagnosticMapperBase {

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
