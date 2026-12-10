package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.query.Query;

/**
 * A highlighter offers methods for highlighting query terms in the text of a search result.
 * @param <T> - The JAXB element specific to the data view.
 */
public interface Highlighter<T> {

	/**
	 * Highlights the first occurrence of the terms form the query in the given text.
	 * This takes the global highlighting configuration.
	 * @param text - the text to highlight
	 * @param query - the parsed query, offering access to query terms
	 * @return A snippet of the text with the highlighted query term
	 */
	String highlight(String text, Query<?> query);

	/**
	 * Highlights the first occurrence of the terms form the query in the given text. This takes a local highlighting
	 * configuration which may be specific for a data view or backend. or, if it is <code>null</code>, falls back to
	 * the global highlighting config.
	 * @param text - the text to highlight
	 * @param query - the parsed query, offering access to query terms
	 * @param localConfig - highlighting configuration
	 * @return A snippet of the text with the highlighted query term
	 */
	String highlight(String text, Query<?> query, Configuration.SearchRetrieveFragmentFormat localConfig);

	/**
	 * Highlights the first occurrence of the terms form the query in the given text returning XML/JAXB output.<p/>
	 *
	 * This takes the global highlighting configuration.
	 *
	 * @param text - the text to highlight
	 * @param query - the parsed query, offering access to query terms
	 * @return A snippet of the text with the highlighted query term
	 */
	T highlightToXml(String text, Query<?> query);

	/**
	 * Highlights the first occurrence of the terms form the query in the given text returning XML/JAXB output.<p/>
	 *
	 * This takes a local highlighting configuration which may be specific for a data view or backend. or, if it is
	 * <code>null</code>, falls back to the global highlighting config.
	 *
	 * @param text - the text to highlight
	 * @param query - the parsed query, offering access to query terms
	 * @param localConfig - highlighting configuration
	 * @return A snippet of the text with the highlighted query term
	 */
	T highlightToXml(String text, Query<?> query, Configuration.SearchRetrieveFragmentFormat localConfig);
}
