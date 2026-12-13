package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.adapter.DiagnosticMapperBase;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.properties.IfBuildProperty;
import io.vertx.sqlclient.DatabaseException;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.net.UnknownHostException;
import java.util.List;
import java.util.NoSuchElementException;
import org.jboss.logging.Logger;

/**
 * The {@link SqlDiagnosticMapper} adds SRU diagnostics for exceptions thrown during SQL backend requests.
 */
@Singleton
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public class SqlDiagnosticMapper extends DiagnosticMapperBase {

	private static final Logger LOG = Logger.getLogger(SqlDiagnosticMapper.class);

	@Inject
	public SqlDiagnosticMapper(Explain explainOperation) {
		super(explainOperation);
	}

	public List<DiagnosticComplexType> map(String backend, Throwable throwable) {

		// 1. unwrap
		Throwable root = unwrap(throwable);
		LOG.errorf("error in SQL query: %s, %s", root.getClass().getName(), root.getMessage());

		if (isTimeoutOrConnectIssue(root)) {
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_RECORD_TEMPORARILY_UNAVAILABLE,
					backend,
					"Timeout querying backend '" + backend + "'.");
		}

		if (root instanceof UnknownHostException e) {
			// would not make sense to query for records
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_GENERAL_SYSTEM_ERROR, backend, "unknown host for backend '" + backend + "'.");
		}

		if (root instanceof NoSuchElementException e) {
			// from bad access to SQL response, would make sense to query for records
			return List.of(buildDiagnostic(
					SRUConstants.SRU_RESULT_SET_CREATED_WITH_VALID_PARTIAL_RESULTS_AVAILABLE,
					null,
					"configuration error for backend '" + backend + "': " + e.getMessage()));
		}

		if (root instanceof DatabaseException e) {
			// superclass of io.vertx.mysqlclient.MySQLException etc.
			// backend is responding, so querying for records would be possible
			return buildDiagnosticForTopLevelResources(
					SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
					backend,
					"error querying backend '" + backend + "': " + e.getMessage());
		}

		return buildDiagnosticForTopLevelResources(
				SRUConstants.SRU_GENERAL_SYSTEM_ERROR,
				backend,
				"Unexpected error querying backend '" + backend + "': " + root.getMessage());
	}
}
