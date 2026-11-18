package de.ulbms.scdh.search.fcs.database;

import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Uni;
import java.util.List;

public interface SearchRetrieveProvider {

	/**
	 * Runs a basic search in the resource given by ID.
	 * @param query - the parsed CQL query
	 * @param resourceId - the resource's ID
	 * @return A list of {@link ResourceType} objects representing <code>fcs:Resource</code> elements.
	 */
	Uni<List<ResourceType>> asyncBasicSearch(CQLQueryParser.CQLQuery query, String resourceId);
}
