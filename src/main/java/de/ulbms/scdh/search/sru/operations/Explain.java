package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.model.response.ExplainResponseDefinition;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;

/**
 * A bean for making the explain SRU response.
 */
@RequestScoped
public class Explain {

	@Inject
	protected RecordDefinition recordDefinition;

	@Inject
	Configuration.SRU sru;

	ObjectFactory objectFactory = new ObjectFactory();

	/**
	 * This actually makes and returns the <code>sruResponse:explainResponse</code> element.
	 * @return The complete SRU explain response ready for marshaling to XML.
	 */
	protected ExplainResponseDefinition createExplainResponse() {
		ExplainResponseDefinition response = new ExplainResponseDefinition();
		response.setVersion(sru.version());
		response.setRecord(recordDefinition);
		return response;
	}

	public Uni<JAXBElement<ExplainResponseDefinition>> explainAsync() {
		return Uni.createFrom()
				.item(createExplainResponse())
				.onItem()
				.transform(i -> objectFactory.createExplainResponse(i));
	}
}
