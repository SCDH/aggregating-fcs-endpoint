package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;

/**
 * This is an {@link EndpointDescriptionProvider} accumulates the resource metadata from the Solr backend.
 */
@RequestScoped
public class SolrEndpointDescription implements EndpointDescriptionProvider {

	ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Uni<EndpointDescription> getAsync() {
		EndpointDescription description = endpointDescriptionObjectFactory.createEndpointDescription();
		return Uni.createFrom().item(description);
	}
}
