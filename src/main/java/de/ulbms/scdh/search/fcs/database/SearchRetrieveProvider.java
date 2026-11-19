package de.ulbms.scdh.search.fcs.database;

import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Multi;

public interface SearchRetrieveProvider {

	/**
	 * Runs a basic search in the resource given by ID.
	 * @param query - the parsed CQL query
	 * @return A list of {@link ResourceType} objects representing a batch <code>fcs:Resource</code> elements from one search backend (or top-level resource).
	 */
	Multi<SearchBatch<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query);
}
