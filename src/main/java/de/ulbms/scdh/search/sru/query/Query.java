package de.ulbms.scdh.search.sru.query;

import de.ulbms.scdh.search.sru.model.response.EchoedSearchRetrieveRequestDefinition;

public interface Query<T> {

	String queryType();

	String rawQuery();

	String version();

	T parsedQuery();

	EchoedSearchRetrieveRequestDefinition echo();
}
