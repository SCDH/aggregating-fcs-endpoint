package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.ResourceBackendMapping;
import de.ulbms.scdh.search.fcs.adapter.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.fcs.model.endpoint.Resources;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ExtensionDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import io.quarkus.cache.CacheResult;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;
import java.util.*;
import org.jboss.logging.Logger;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element if the
 * <code>x-fcs-endpoint-description</code> request parameter is set to <code>true</code>.
 */
@ApplicationScoped
public class Explain extends de.ulbms.scdh.search.sru.operations.Explain {

	private static final Logger LOG = Logger.getLogger(Explain.class);

	@Any
	@Inject
	protected Instance<EndpointDescriptionProvider> endpointDescriptionProviders;

	ObjectFactory responseObjectFactory = new ObjectFactory();

	de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory endpointObFac =
			new de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory();

	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync(Request request, boolean fcsDescription) {
		if (!fcsDescription) {
			return super.explainAsync(request);
		}
		return getBackendMap().map(resourceBackendMapping -> toXml(resourceBackendMapping.resources(), request));
	}

	/**
	 * This collects all the endpoint descriptions from the backends and returns them in an immutable record.
	 * The record is suitable for mapping resources to backends and gathering the resources for the <code>explain</code>
	 * operation.<p/>
	 *
	 * Note, that this method is cached. Thus, using it for getting the backend for a given resource PID is in-expensive!
	 *
	 * @see <a href="https://quarkus.io/guides/cache/#annotations-api">Quarkus Docs about Caching</a>
	 */
	@CacheResult(cacheName = "fcs-endpoint-descriptions")
	public Uni<ResourceBackendMapping> getBackendMap() {
		LOG.infof(
				"constructing the backend map for %s backends",
				endpointDescriptionProviders.stream().toList().size());
		return Multi.createFrom()
				.iterable(endpointDescriptionProviders)
				.onItem()
				.transformToMultiAndMerge(provider -> provider.getAsync())
				.collect()
				.asList()
				.map(batches -> {
					Map<String, String> recordsByBackend = new HashMap<>();
					List<Resource> resources = new ArrayList<>();
					Map<String, Throwable> errors = new HashMap<>();
					for (var batch : batches) {
						for (var pid : batch.pids()) {
							recordsByBackend.put(pid, batch.backend());
						}
						resources.addAll(batch.resources());
						if (batch.error().isPresent()) {
							errors.put(batch.backend(), batch.error().get());
						}
					}
					return new ResourceBackendMapping(
							Map.copyOf(recordsByBackend), List.copyOf(resources), Map.copyOf(errors));
				});
	}

	public Multi<JAXBElement<ExplainResponseDefinition>> stream(Request request, boolean fcsDescription) {
		if (!fcsDescription) {
			return super.explainAsync(request).toMulti();
		}
		return Multi.createFrom()
				.iterable(endpointDescriptionProviders)
				.onItem()
				.transformToMultiAndMerge(provider -> provider.getAsync())
				.map(results -> results.resources().stream()
						.map(result -> (List<Resource>) result)
						.flatMap(List::stream)
						.toList())
				.map(resources -> toXml(resources, request));
	}

	protected JAXBElement<ExplainResponseDefinition> toXml(List<Resource> batch, Request request) {
		ExplainResponseDefinition explainResponseDefinition = createExplainResponse(request);
		ExtensionDefinition extension = responseObjectFactory.createExtensionDefinition();
		EndpointDescription endpointDescription = new EndpointDescription();
		Resources resources = new Resources();
		endpointDescription.setResources(resources);
		extension.getAny().add(endpointDescription);
		resources.getResource().addAll(batch);
		explainResponseDefinition.setExtraResponseData(extension);
		return responseObjectFactory.createExplainResponse(explainResponseDefinition);
	}
}
