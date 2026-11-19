package de.ulbms.scdh.search.fcs.database.solr;

import jakarta.enterprise.context.ApplicationScoped;
import org.apache.solr.client.solrj.request.SolrQuery;

@ApplicationScoped
public class SolrQueryAdapter {

	public SolrQuery get(SolrConfigMapping.Query config) {
		SolrQuery query = new SolrQuery();
		query.set("q", config.q());
		query.set("fl", config.fl());
		return query;
	}
}
