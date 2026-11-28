package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * The {@link SqlDiagnosticMapper} adds SRU diagnostics for exceptions thrown during SQL backend requests.
 */
@ApplicationScoped
public class SqlDiagnosticMapper {

	private static final Logger LOG = Logger.getLogger(SqlDiagnosticMapper.class);

	public DiagnosticComplexType map(String backend, Throwable throwable) {
		LOG.errorf("error in count query: %s", throwable.getMessage());
		return null; // TODO
	}
}
