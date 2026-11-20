package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.query.Query;

public interface QueryBuilder<S extends Query<?>, T, C> {

	String from();

	String to();

	Class<S> fromClass();

	// T build(S sourceQuery, SolrConfigMapping.Collection configuration);

	T build(Query<?> sourceQuery, SolrConfigMapping.Collection configuration);
}
