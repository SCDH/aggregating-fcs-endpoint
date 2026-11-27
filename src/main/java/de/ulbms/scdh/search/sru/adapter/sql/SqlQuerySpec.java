package de.ulbms.scdh.search.sru.adapter.sql;

/**
 * A {@link SqlQuerySpec} is a record that contains components for making SQL queries.
 * @param whereClause - the where clause of the query
 * @param nextWildcard - the number for the next wildcard
 */
public record SqlQuerySpec(String whereClause, int nextWildcard) {
	public SqlQuerySpec {
		whereClause = (whereClause == null || whereClause.isBlank()) ? "1 = 1" : whereClause;
	}
}
