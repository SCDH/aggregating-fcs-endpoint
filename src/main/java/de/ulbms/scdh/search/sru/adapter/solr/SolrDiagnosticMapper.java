package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.adapter.DiagnosticMapperBase;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import eu.clarin.sru.server.SRUConstants;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import org.apache.solr.client.solrj.RemoteSolrException;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.common.SolrException;

/**
 * The {@link SolrDiagnosticMapper} maps Solr exceptions to SRU diagnostics.
 */
@Singleton
public class SolrDiagnosticMapper extends DiagnosticMapperBase {

	@Inject
	public SolrDiagnosticMapper(Explain explainOperation) {
		super(explainOperation);
	}

	public List<DiagnosticComplexType> map(String backend, Throwable throwable) {
		// 1. unwrap exception from completable future
		Throwable root = unwrap(throwable);

		if (root instanceof RemoteSolrException e) {
			return handleRemoteException(backend, e);
		}

		if (root instanceof SolrServerException e) {
			if (isTimeoutOrConnectIssue(e.getCause())) {
				return buildDiagnosticForTopLevelResources(
						SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
						backend,
						"Resource '" + backend + "' is temporarily unreachable (timeout/connection error).");
			}
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
					backend,
					"Solr server error on resource " + backend + ": " + e.getMessage());
		}

		if (isTimeoutOrConnectIssue(root)) {
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					backend,
					"Timeout querying resource '" + backend + "'.");
		}

		return buildDiagnosticForTopLevelResources(
				SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
				backend,
				"Unexpected error querying resource '" + backend + "': " + root.getMessage());
	}

	/**
	 * Evaluates the HTTP status code of the Solr client and makes according diagnostic.
	 */
	private List<DiagnosticComplexType> handleRemoteException(String backend, RemoteSolrException exception) {
		int code = exception.code();
		String mesg = exception.getMessage();

		if (code == SolrException.ErrorCode.BAD_REQUEST.code) {
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_QUERY_SYNTAX_ERROR,
					backend,
					"Query not supported or invalid on resource '" + backend + "': " + mesg);
		}
		if (code == SolrException.ErrorCode.SERVICE_UNAVAILABLE.code
				|| code == SolrException.ErrorCode.SERVER_ERROR.code) {
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					backend,
					"Solr backend error (HTTP " + code + ") on resource '" + backend + "'.");
		}
		return buildDiagnosticForTopLevelResources(
				SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
				backend,
				"Solr returned HTTP " + code + " for resource '" + backend + "': " + mesg);
	}
}
