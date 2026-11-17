package de.ulbms.scdh.search.fcs.database.solr;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.apache.solr.client.solrj.impl.HttpSolrClient;

/**
 * A bean with a method that produces {@link HttpSolrClient} instances.<p/>
 *
 * {@link HttpSolrClient} are preferred over {@link org.apache.solr.client.solrj.SolrClient} because they offer async
 * request methods, which is important for non-blocking IO.
 */
@ApplicationScoped
public class ClientProvider {

	private final SolrConfigMapping solrConfigMapping;

	private HttpSolrClient.BuilderBase<?, ?> builder;

	public ClientProvider(SolrConfigMapping solrConfigMapping) {
		this.solrConfigMapping = solrConfigMapping;
		this.createClient();
	}

	protected void createClient() {
		builder = HttpSolrClient.builder(solrConfigMapping.baseUrl());
		builder.withDefaultCollection(solrConfigMapping.collection());
	}

	@Produces
	protected HttpSolrClient provide() {
		return builder.build();
	}
}
