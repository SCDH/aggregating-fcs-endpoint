package de.ulbms.scdh.search.sru.query;

import de.ulbms.scdh.search.sru.model.response.EchoedSearchRetrieveRequestDefinition;
import de.ulbms.scdh.search.sru.operations.SearchRetrieve;
import java.util.List;

/**
 * A {@link Query} is a record of a user query coming in on the SRU endpoint. The record stores the raw unparsed query
 * String, which was passed in as a request parameter, the parsed query, the SRU version (which may modify the parsed
 * query) and may provide an echo of the query in parsed form.
 *
 * @param <T> - The type of the parsed query.
 */
public interface Query<T> {

	/**
	 * The query type passed in as queryType parameter.
	 */
	String queryType();

	/**
	 * The raw, unparsed query.
	 */
	String rawQuery();

	/**
	 * The SRU version requested.
	 */
	String version();

	/**
	 * The parsed query.
	 */
	T parsedQuery();

	/**
	 * Returns the search terms contained in the query. This may help highlighting matches the result.
	 */
	List<String> terms();

	/**
	 * An echo of the query for the SRU response.
	 */
	EchoedSearchRetrieveRequestDefinition echo();

	/**
	 * Returns the {@link SearchRetrieve} handler for processing the query. This handler is a capability in the sense
	 * of Clarin FCS.<p/>
	 *
	 * Architectural notice: By injecting the {@link SearchRetrieve} operation bean into the query, a concrete query
	 * type can be passed to it. And exactly this is required for bean lookup in the processing downstream of
	 * {@link SearchRetrieve}. The alternative would be to re-engineer the type of the concrete query, which entails
	 * compile-time no-op code like self-casting.
	 *
	 * @return - the right {@link SearchRetrieve} for processing query type <code>T</code>.
	 */
	SearchRetrieve getHandler();
}
