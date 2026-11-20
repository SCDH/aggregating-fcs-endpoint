package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.SRUConstants;
import jakarta.enterprise.context.ApplicationScoped;
import org.apache.solr.client.solrj.request.SolrQuery;

/**
 * The {@link SolrCqlAdapter} converts a CQL query to a Solr query.
 */
@ApplicationScoped
public class SolrCqlAdapter implements QueryBuilder<CQLQueryParser.CQLQuery, SolrQuery, SolrConfigMapping.Collection> {

	public static final String SOLR_QUERY_TYPE = "solr";

	@Override
	public String from() {
		return SRUConstants.SRU_QUERY_TYPE_CQL;
	}

	@Override
	public String to() {
		return SOLR_QUERY_TYPE;
	}

	@Override
	public Class<CQLQueryParser.CQLQuery> fromClass() {
		return CQLQueryParser.CQLQuery.class;
	}

	@Override
	public SolrQuery build(Query<?> sourceQuery, SolrConfigMapping.Collection collectionConfig) {
		SolrConfigMapping.Query config = collectionConfig.query();
		SolrQuery query = new SolrQuery();
		query.set("q", config.q());
		query.set("fl", config.fl());
		return query;
	}
}
