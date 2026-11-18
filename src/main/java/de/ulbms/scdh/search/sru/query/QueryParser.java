package de.ulbms.scdh.search.sru.query;

public interface QueryParser<T> {

	String getQueryType();

	Query<T> parse(String version, String query);
}
