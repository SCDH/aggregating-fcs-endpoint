package de.ulbms.scdh.search.fcs.database;

import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Multi;

public interface SearchRetrieveProvider {

	/**
	 * Runs a basic search against a backend.
	 * @param query - the parsed CQL query
	 * @return A {@link SearchBatch} with a list <code>sruResponse:Record</code> elements and additional data from the search
	 */
	Multi<SearchBatch> asyncBasicSearch(CQLQueryParser.CQLQuery query);
}
