package de.ulbms.scdh.search.sru.adapter.solr;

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
public class SolrClientRegistry {

	private static final Logger LOG = Logger.getLogger(SolrClientRegistry.class);

	public static final String NAME_PREFIX = "solr-";

	/**
	 * A {@link ResourceTarget} is an immutable container bundling a Solr client, a configuration and a unique internal name.
	 * @param client - the Solr client
	 * @param config - the configuration bound to this Solr client
	 * @param name - the unique name of the Solr client as used in the configuration
	 */
	public record ResourceTarget(HttpSolrClient client, SolrConfigMapping.Collection config, String name) {}
	;

	// one real clients per Solr base URL
	private final Map<String, HttpSolrClient> clientsByUrl = new ConcurrentHashMap<>();

	private final Map<String, ResourceTarget> clientsByResource = new ConcurrentHashMap<>();

	private final List<ResourceTarget> endpointDescriptionClients = new CopyOnWriteArrayList<>();

	private final List<ResourceTarget> allTargets = new CopyOnWriteArrayList<>();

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
						ResourceTarget target = new ResourceTarget(client, collection, NAME_PREFIX + databaseId);
						allTargets.add(target);
						for (String resourceId : collection.resources()) {
							clientsByResource.put(resourceId, target);
						}
						if (collection.dynamicResources()) {
							endpointDescriptionClients.add(target);
						}
					}
				}
			}
		}
	}

	public ResourceTarget getTarget(String resourceId) {
		ResourceTarget target = clientsByResource.get(resourceId);
		if (target == null) {
			LOG.errorf("unknown resource: %s");
		}
		return target;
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
	public List<ResourceTarget> getAllTargets() {
		return List.copyOf(allTargets);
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
