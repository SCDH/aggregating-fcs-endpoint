package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import eu.clarin.sru.server.SRUConstants;
import jakarta.enterprise.context.ApplicationScoped;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.apache.solr.client.solrj.RemoteSolrException;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.common.SolrException;

/**
 * The {@link SolrDiagnosticMapper} maps Solr exceptions to SRU diagnostics.
 */
@ApplicationScoped
public class SolrDiagnosticMapper {

	public DiagnosticComplexType map(String resourceId, Throwable throwable) {
		// 1. unwrap exception from completable future
		Throwable root = unwrap(throwable);

		if (root instanceof RemoteSolrException e) {
			return handleRemoteException(resourceId, e);
		}

		if (root instanceof SolrServerException e) {
			if (isTimeoutOrConnectIssue(e.getCause())) {
				return buildDiagnostic(
						SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
						"Resource '" + resourceId + "' is temporarily unreachable (timeout/connection error).",
						e.getMessage());
			}
			return buildDiagnostic(
					SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
					"Solr server error on resource " + resourceId + ": " + e.getMessage(),
					e.getMessage());
		}

		if (isTimeoutOrConnectIssue(root)) {
			return buildDiagnostic(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					"Timeout querying resource '" + resourceId + "'.",
					root.getMessage());
		}

		return buildDiagnostic(
				SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
				"Unexpected error querying resource '" + resourceId + "': " + root.getMessage(),
				root.getMessage());
	}

	/**
	 * Evaluates the HTTP status code of the Solr client and makes according diagnostic.
	 */
	private DiagnosticComplexType handleRemoteException(String resourceId, RemoteSolrException exception) {
		int code = exception.code();
		String mesg = exception.getMessage();

		if (code == SolrException.ErrorCode.BAD_REQUEST.code) {
			return buildDiagnostic(
					SRUConstants.SRU_QUERY_SYNTAX_ERROR,
					"Query not supported or invalid on resource '" + resourceId + "': " + mesg,
					mesg);
		}
		if (code == SolrException.ErrorCode.SERVICE_UNAVAILABLE.code
				|| code == SolrException.ErrorCode.SERVER_ERROR.code) {
			return buildDiagnostic(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					"Solr backend error (HTTP " + code + ") on resource '" + resourceId + "'.",
					mesg);
		}
		return buildDiagnostic(
				SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
				"Solr returned HTTP " + code + " for resource '" + resourceId + "': " + mesg,
				mesg);
	}

	private Throwable unwrap(Throwable throwable) {
		Throwable current = throwable;
		while ((current instanceof CompletionException || current instanceof ExecutionException)
				&& current.getCause() != null) {
			current = current.getCause();
		}
		return current;
	}

	private boolean isTimeoutOrConnectIssue(Throwable t) {
		return t instanceof TimeoutException || t instanceof SocketTimeoutException || t instanceof ConnectException;
	}

	private DiagnosticComplexType buildDiagnostic(String uri, String details, String message) {
		DiagnosticComplexType diag = new DiagnosticComplexType();
		diag.setUri(uri);
		diag.setDetails(details);
		diag.setMessage(message);
		return diag;
	}
}
