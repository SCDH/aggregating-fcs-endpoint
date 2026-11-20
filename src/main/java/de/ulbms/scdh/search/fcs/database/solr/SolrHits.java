package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.enterprise.context.ApplicationScoped;
import org.apache.solr.client.solrj.response.QueryResponse;

@ApplicationScoped
public class SolrHits implements DataView<QueryResponse, SolrConfigMapping.Collection> {

	@Override
	public String identifier() {
		return Constants.NS_HITS;
	}

	@Override
	public Class<QueryResponse> forInput() {
		return QueryResponse.class;
	}

	@Override
	public SearchBatch toXml(QueryResponse item, SolrConfigMapping.Collection configuration) {
		throw new RuntimeException();
	}
}
