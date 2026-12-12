package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.ResourceBackendMapping;
import de.ulbms.scdh.search.fcs.adapter.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.fcs.model.endpoint.Resources;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ExtensionDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.query.QueryParser;
import io.quarkus.cache.CacheResult;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;
import java.math.BigInteger;
import java.util.*;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element if the
 * <code>x-fcs-endpoint-description</code> request parameter is set to <code>true</code>.
 */
@ApplicationScoped
public class Explain extends de.ulbms.scdh.search.sru.operations.Explain {

	public static final String EXPLAIN_CACHE_KEY = "fcs-endpoint-descriptions";

	private static final Logger LOG = Logger.getLogger(Explain.class);

	final Instance<EndpointDescriptionProvider> endpointDescriptionProviders;
	final Instance<QueryParser<?>> queryParsers;
	final Instance<DataView<?, ?>> dataViews;

	ObjectFactory responseObjectFactory = new ObjectFactory();

	@Inject
	public Explain(
			@Any Instance<EndpointDescriptionProvider> endpointDescriptionProviders,
			Instance<QueryParser<?>> queryParsers,
			Instance<DataView<?, ?>> dataViews) {
		this.endpointDescriptionProviders = endpointDescriptionProviders;
		this.queryParsers = queryParsers;
		this.dataViews = dataViews;
	}

	/**
	 * Request all backends for endpoint descriptions and merge them in into a <code>&lt;sru:ExplainResponse&gt;</code>
	 * element.
	 * @param fcsDescription - the value of the <code>x-fcs-endpoint-description</code> request parameter
	 * @return the <code>&lt;sru:ExplainResponse&gt;</code>
	 */
	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync(boolean fcsDescription, String version) {
		if (!fcsDescription) {
			return super.explainAsync(version);
		}
		return getBackendMap().map(resourceBackendMapping -> toXml(resourceBackendMapping.resources(), version));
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
	@CacheResult(cacheName = EXPLAIN_CACHE_KEY)
	public Uni<ResourceBackendMapping> getBackendMap() {
		LOG.infof(
				"constructing the backend map for %s backends",
				endpointDescriptionProviders.stream().toList().size());
		return Multi.createFrom()
				.iterable(endpointDescriptionProviders)
				.onItem()
				.transformToMultiAndMerge(EndpointDescriptionProvider::getAsync)
				.collect()
				.asList()
				.map(batches -> {
					Map<String, String> backendByResource = new HashMap<>();
					Map<String, Set<String>> resourcesByBackend = new HashMap<>();
					Map<String, List<String>> topLevelResourcesByBackend = new HashMap<>();
					List<Resource> resources = new ArrayList<>();
					Map<String, Throwable> errors = new HashMap<>();
					for (var batch : batches) {
						resourcesByBackend.put(batch.backend(), batch.pids());
						topLevelResourcesByBackend.put(
								batch.backend(),
								batch.resources().stream().map(Resource::getPid).toList());
						for (var pid : batch.pids()) {
							backendByResource.put(pid, batch.backend());
						}
						resources.addAll(batch.resources());
						if (batch.error().isPresent()) {
							errors.put(batch.backend(), batch.error().get());
						}
					}
					return new ResourceBackendMapping(
							Map.copyOf(backendByResource),
							Map.copyOf(topLevelResourcesByBackend),
							Map.copyOf(resourcesByBackend),
							List.copyOf(resources),
							Map.copyOf(errors));
				});
	}

	protected JAXBElement<ExplainResponseDefinition> toXml(List<Resource> batch, String version) {
		ExplainResponseDefinition explainResponseDefinition = createExplainResponse(version);
		ExtensionDefinition extension = responseObjectFactory.createExtensionDefinition();
		EndpointDescription endpointDescription = new EndpointDescription();
		endpointDescription.setVersion(BigInteger.valueOf(2));
		endpointDescription.setCapabilities(getCapabilities());
		endpointDescription.setSupportedDataViews(getDataViews());
		Resources resources = new Resources();
		endpointDescription.setResources(resources);
		extension.getAny().add(endpointDescription);
		resources.getResource().addAll(batch);
		explainResponseDefinition.setExtraResponseData(extension);
		return responseObjectFactory.createExplainResponse(explainResponseDefinition);
	}

	protected EndpointDescription.Capabilities getCapabilities() {
		EndpointDescription.Capabilities capabilities = new EndpointDescription.Capabilities();
		for (var cap : queryParsers.stream().map(QueryParser::getCapability).collect(Collectors.toSet())) {
			capabilities.getCapability().add(cap.toString());
		}
		return capabilities;
	}

	protected EndpointDescription.SupportedDataViews getDataViews() {
		EndpointDescription.SupportedDataViews dvs = new EndpointDescription.SupportedDataViews();
		Set<String> seen = new HashSet<>();
		for (var dv : dataViews) {
			if (seen.contains(dv.uri())) continue;
			seen.add(dv.uri());
			EndpointDescription.SupportedDataViews.SupportedDataView dataView =
					new EndpointDescription.SupportedDataViews.SupportedDataView();
			dataView.setId(dv.uri());
			dataView.setValue(dv.type());
			dataView.setDeliveryPolicy("send-by-default");
			dvs.getSupportedDataView().add(dataView);
		}
		return dvs;
	}
}
