package de.ulbms.scdh.search.sru.adapter.sql;

import java.util.List;

/**
 * A {@link SqlQuerySpec} is a record that contains components for making SQL queries.
 * @param whereClause - the where clause of the query
 * @param parameters - the list of parameters for replacing wildcards in the query template
 * @param nextWildcard - the number for the next wildcard
 */
public record SqlQuerySpec(String whereClause, List<Object> parameters, int nextWildcard) {
	public SqlQuerySpec {
		whereClause = (whereClause == null || whereClause.isBlank()) ? "1 = 1" : whereClause;
		parameters = parameters == null ? List.of() : List.copyOf(parameters);
	}
}
