package de.ulbms.scdh.search.sru.query;

import java.net.URI;

/**
 * A {@link QueryParser} allows to parse the raw query given as string in a SRU parameter into the parse tree
 * of a query language.
 *
 * @param <T> - The type of the parsed query language.
 */
public interface QueryParser<T> {

	/**
	 * Returns the query type, important for selecting the right parser. This will be compared to <code>queryType</code>
	 * parameter.
	 */
	String getQueryType();

	/**
	 * Returns the URI describing the capability of this parser.
	 */
	URI getCapability();

	/**
	 * Parsers the query.
	 * @param version - the SRU version, e.g. 1.2, 2.0 etc.
	 * @param query - the raw query.
	 * @return - the parsed query contained in {@link Query} record.
	 */
	Query<T> parse(String version, String query);
}
