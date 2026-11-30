package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.query.Query;

/**
 * An implementation of the {@link QueryBuilder} interface translates SRU/FCS queries, e.g. CQL, to backend requests,
 * e.g. a Solr query.
 * @param <S> - The source query language, e.g., CQL
 * @param <T> - The target query language on the backend, e.g., Solr query language or SQL
 * @param <C> - A configuration object, the type of which is determined by the {@link SearchRetrieveAdapter} implementation
 */
public interface QueryBuilder<S extends Query<?>, T, C> {

	/**
	 * Returns the query language to convert from.
	 * @return - a string like <code>cql</code>
	 */
	String from();

	/**
	 * Returns the query language to convert to.
	 * @return - a string like <code>solr</code>
	 */
	String to();

	/**
	 * The class of the query language to convert from.
	 * @return - a class
	 */
	Class<S> fromClass();

	/**
	 * Builds the query in the target form the query in the source language
	 * @param sourceQuery - the source query
	 * @param configuration - a configuration
	 * @param startRecord - the starting record for SRU pagination
	 * @param maximumRecords - the maximum number of records for SRU pagination
	 * @return - the query in the target language
	 */
	T build(S sourceQuery, C configuration, int startRecord, int maximumRecords);
}
