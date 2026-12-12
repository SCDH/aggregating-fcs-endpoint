package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.fcs.operations.Explain;
import de.ulbms.scdh.search.sru.adapter.DiagnosticMapperBase;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.properties.IfBuildProperty;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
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
		LOG.errorf("error in count query: %s", throwable.getMessage());

		// 1. unwrap
		Throwable root = unwrap(throwable);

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
}
