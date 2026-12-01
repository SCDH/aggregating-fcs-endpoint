package de.ulbms.scdh.search.sru.adapter.solr;

import de.ulbms.scdh.search.sru.adapter.Backend;
import de.ulbms.scdh.search.sru.adapter.BackendRegistry;
import io.quarkus.runtime.Startup;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.jboss.logging.Logger;

@Startup
@ApplicationScoped
public class SolrClientRegistry
		implements BackendRegistry<HttpSolrClient, SolrConfigMapping.Collection, SolrClientRegistry.ResourceTarget> {

	private static final Logger LOG = Logger.getLogger(SolrClientRegistry.class);

	public static final String SOLR_BACKEND = "solr";

	/**
	 * A {@link ResourceTarget} is an immutable container bundling a Solr backend, a configuration and a unique internal name.
	 * @param backend - the Solr backend
	 * @param config - the configuration bound to this Solr backend
	 * @param name - the unique name of the Solr backend as used in the configuration
	 */
	public record ResourceTarget(HttpSolrClient backend, SolrConfigMapping.Collection config, String name)
			implements Backend<HttpSolrClient, SolrConfigMapping.Collection> {
		@Override
		public String type() {
			return SOLR_BACKEND;
		}
	}
	;

	// one real clients per Solr base URL
	private final Map<String, HttpSolrClient> clientsByUrl = new ConcurrentHashMap<>();

	private final List<ResourceTarget> endpointDescriptionClients = new CopyOnWriteArrayList<>();

	private final Map<String, ResourceTarget> clientsByCollection = new ConcurrentHashMap<>();

	@Inject
	public SolrClientRegistry(SolrConfigMapping config) {
		if (config.databases() == null) {
			LOG.errorf("no databases configured");
		} else {
			for (String databaseId : config.databases().keySet()) {
				SolrConfigMapping.Database db = config.databases().get(databaseId);
				if (db.type() != null && "solr".equals(db.type())) {
					SolrConfigMapping.SolrConfig cfg = db.solr();
					HttpSolrClient.BuilderBase<?, ?> builder = HttpSolrClient.builder(cfg.baseUrl());
					HttpSolrClient client = builder.build();
					LOG.debugf("Solr client created for %s", cfg.baseUrl());
					clientsByUrl.put(cfg.baseUrl(), client);
					for (SolrConfigMapping.Collection collection : cfg.collections()) {
						ResourceTarget target =
								new ResourceTarget(client, collection, databaseId + "-" + collection.name());
						clientsByCollection.put(target.name, target);
						if (collection.dynamicResources()) {
							endpointDescriptionClients.add(target);
						}
					}
				}
			}
		}
	}

	/**
	 * Returns all {@link ResourceTarget}s which are a source of dynamic endpoint descriptions.
	 */
	public List<ResourceTarget> getEndpointDescriptionSources() {
		return List.copyOf(endpointDescriptionClients);
	}

	/**
	 * Returns all {@link ResourceTarget}s.
	 */
	@Override
	public List<ResourceTarget> getAll() {
		return List.copyOf(clientsByCollection.values());
	}

	@Override
	public ResourceTarget get(String name) {
		return clientsByCollection.get(name);
	}

	@PreDestroy
	void closeAll() {
		clientsByUrl.values().forEach(client -> {
			try {
				client.close();
			} catch (IOException ignored) {
				LOG.infof("could not close Solr client");
			}
		});
	}
}
