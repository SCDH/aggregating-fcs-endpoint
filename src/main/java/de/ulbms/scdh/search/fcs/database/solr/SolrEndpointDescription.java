package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.*;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import javax.naming.InterruptedNamingException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrException;
import org.jboss.logging.Logger;

/**
 * This is an {@link EndpointDescriptionProvider} accumulates the resource metadata from the Solr backend.
 */
@RequestScoped
public class SolrEndpointDescription implements EndpointDescriptionProvider {

	private static final Logger LOG = Logger.getLogger(InterruptedNamingException.class);

	@Inject
	HttpSolrClient client;

	@Inject
	protected SolrConfigMapping.EndpointDescription config;

	@Inject
	protected SolrConfigMapping.Fields fields;

	ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Uni<EndpointDescription> getAsync() {
		SolrQuery query = new SolrQuery("q", config.q(), "fl", config.fl());
		query.setRows(10);
		QueryRequest request = new QueryRequest(query);
		LOG.debugf("Solr query for endpoint description: %s", query.toQueryString());

		// Because requestAsync(...) returns a standard Java CompletableFuture, we can bridge it
		// directly into SmallRye Mutiny using Uni.createFrom().completionStage(...).
		// This keeps the code free from blocking IO.
		return Uni.createFrom()
				.completionStage(() -> client.requestAsync(request))
				.map(QueryResponse::new)
				.map(this::transformResponse)
				.ifNoItem()
				.after(Duration.ofSeconds(config.timeout()))
				.fail()
				.onFailure(SolrException.class)
				.invoke(e -> {
					LOG.errorf("failed get endpoint description data from Solr: %s", e.getMessage());
					// TODO exception handling
				});
	}

	protected EndpointDescription transformResponse(QueryResponse response) {
		EndpointDescription description = endpointDescriptionObjectFactory.createEndpointDescription();
		Resources resources = endpointDescriptionObjectFactory.createResources();
		for (SolrDocument doc : response.getResults()) {
			Resource r = endpointDescriptionObjectFactory.createResource();
			r.setPid((String) doc.getFieldValue(config.pidField()));
			r.setLandingPageURI((String) doc.getFieldValue(config.landingPageUriField()));
			Resource.Languages languages = new Resource.Languages();
			Collection<?> langs = doc.getFieldValues(config.languagesField());
			if (langs != null && !langs.isEmpty()) {
				languages
						.getLanguage()
						.addAll(langs.stream().map(String::valueOf).toList());
			}
			r.setLanguages(languages);
			resources.getResource().add(r);
			List<SolrDocument> properties = doc.getChildDocuments();
			if (properties == null) {
				LOG.debugf("no resource properties for %s", doc.getFieldValue("id"));
			} else {
				LOG.debugf("resource properties for %s", doc.getFieldValue("id"));
				for (SolrDocument prop : doc.getChildDocuments()) {
					Collection<String> types = prop.getFieldValues(fields.type()).stream()
							.map(String::valueOf)
							.toList();
					if (types.contains(config.resourcePropertyType())) {
						String key = (String) prop.getFieldValue(fields.key());
						String value = (String) prop.getFieldValue(fields.value());
						String lang = (String) prop.getFieldValue(fields.lang());
						if (key != null && value != null && lang != null) {
							I18NString s = new I18NString();
							s.setLang(lang);
							s.setValue(value);
							if (key.equals(config.titleKey())) {
								r.getTitle().add(s);
							} else if (key.equals(config.descriptionKey())) {
								r.getDescription().add(s);
							} else if (key.equals(config.authorKey())) {
								r.getInstitution().add(s);
							} else {
								LOG.debugf("unknown resource property key: %s", key);
							}
						}
					}
				}
			}
		}
		description.setResources(resources);
		return description;
	}
}
