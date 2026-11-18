package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.fcs.model.endpoint.Resources;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ExtensionDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;
import java.util.List;

/**
 * A bean for making the explain SRU response with the nested <code>ed:EndpointDescription</code> element if the
 * <code>x-fcs-endpoint-description</code> request parameter is set to <code>true</code>.
 */
@RequestScoped
public class Explain extends de.ulbms.scdh.search.sru.operations.Explain {

	@Inject
	@All
	protected List<EndpointDescriptionProvider> endpointDescriptionProviders;

	ObjectFactory responseObjectFactory = new ObjectFactory();

	de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory endpointObFac =
			new de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory();

	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync(Request request, boolean fcsDescription) {
		if (!fcsDescription) {
			return super.explainAsync(request);
		}
		// 1. trigger async methods in alls providers
		List<Uni<List<Resource>>> unis = endpointDescriptionProviders.stream()
				.map(EndpointDescriptionProvider::getAsync)
				.toList();
		// 2. handling of edge cases
		if (unis.isEmpty()) {
			return super.explainAsync(request);
		}
		// 3. combine all Unis concurrently and flatten the result
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(result -> (List<Resource>) result)
						.flatMap(List::stream)
						.toList())
				.map(desc -> {
					// 4. put parts of the endpoint description together
					ExplainResponseDefinition explainResponseDefinition = createExplainResponse(request);
					ExtensionDefinition extension = responseObjectFactory.createExtensionDefinition();
					EndpointDescription endpointDescription = new EndpointDescription();
					Resources resources = new Resources();
					endpointDescription.setResources(resources);
					extension.getAny().add(endpointDescription);
					resources.getResource().addAll(desc);
					explainResponseDefinition.setExtraResponseData(extension);
					return responseObjectFactory.createExplainResponse(explainResponseDefinition);
				});
	}
}
