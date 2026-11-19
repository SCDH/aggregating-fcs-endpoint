package de.ulbms.scdh.search.fcs.database.solr;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import java.io.IOException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;

/**
 * A bean with a method that produces {@link HttpSolrClient} instances.<p/>
 *
 * {@link HttpSolrClient} are preferred over {@link org.apache.solr.client.solrj.SolrClient} because they offer async
 * request methods, which is important for non-blocking IO.
 */
@ApplicationScoped
public class ClientProvider {

	private HttpSolrClient.BuilderBase<?, ?> builder;

	private final SolrConfigMapping.SolrConfig config;

	public ClientProvider(SolrConfigMapping solrConfigMapping) {
		config = solrConfigMapping.databases().get("local").solr();
		this.createClient();
	}

	protected void createClient() {
		builder = HttpSolrClient.builder(config.baseUrl());
		builder.withDefaultCollection(config.collection());
	}

	@Produces
	protected HttpSolrClient provide() {
		return builder.build();
	}

	public void closeClient(@Disposes HttpSolrClient client) throws IOException {
		client.close();
	}

	/**
	 * Returns the configuration from which the provided client was made.
	 */
	public SolrConfigMapping.SolrConfig getConfig() {
		return config;
	}
}
