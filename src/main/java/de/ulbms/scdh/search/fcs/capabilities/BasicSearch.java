package de.ulbms.scdh.search.fcs.capabilities;

import de.ulbms.scdh.search.sru.operations.SearchRetrieve;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Clarin FCS Basic Search is an SRU {@link SearchRetrieve} with a CQL query.
 */
@ApplicationScoped
public class BasicSearch extends SearchRetrieve<CQLQueryParser.CQLQuery> {

	@Override
	public Class<CQLQueryParser.CQLQuery> getCapability() {
		return CQLQueryParser.CQLQuery.class;
	}
}
