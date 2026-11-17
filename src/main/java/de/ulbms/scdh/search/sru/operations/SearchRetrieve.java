package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

@RequestScoped
public class SearchRetrieve {

	@Inject
	Configuration.SRU sruConfig;

	protected ObjectFactory responseFactory = new ObjectFactory();

	public SearchRetrieveResponseDefinition createResponse() {
		SearchRetrieveResponseDefinition responseDefinition = responseFactory.createSearchRetrieveResponseDefinition();
		responseDefinition.setVersion(sruConfig.version());
		return responseDefinition;
	}
}
