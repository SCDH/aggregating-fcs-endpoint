package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.*;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.solr.SolrClientRegistry;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.adapter.solr.SolrDiagnosticMapper;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import java.util.Collection;
import java.util.List;
import javax.naming.InterruptedNamingException;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.jboss.logging.Logger;

/**
 * This is an {@link EndpointDescriptionProvider} accumulates the resource metadata from the Solr backend.
 */
@RequestScoped
public class SolrEndpointDescription implements EndpointDescriptionProvider {

	private static final Logger LOG = Logger.getLogger(InterruptedNamingException.class);

	@Inject
	ManagedExecutor managedExecutor;

	@Inject
	SolrClientRegistry clients;

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	SolrDiagnosticMapper diagnosticMapper;

	ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Multi<List<Resource>> getAsync() {
		return Multi.createFrom()
				.iterable(clients.getEndpointDescriptionSources())
				// starts in parallel a Uni pipeline for each resource target
				.onItem()
				.transformToUniAndMerge(this::executeSingle);
	}

	private Uni<List<Resource>> executeSingle(SolrClientRegistry.ResourceTarget target) {
		QueryRequest request = new QueryRequest(
				getSolrQuery(target.config().endpointDescription().query()));
		return Uni.createFrom()
				.completionStage(() ->
						target.client().requestAsync(request, target.config().name()))
				.emitOn(managedExecutor)
				.map(QueryResponse::new)
				.map(r -> transformResponse(r, target.config()))
				.onFailure()
				.recoverWithItem(e -> {
					target.config().resources().forEach(resourceId -> {
						diagnosticContext.add(diagnosticMapper.map(resourceId, e));
					});
					return List.of();
				});
	}

	protected List<Resource> transformResponse(QueryResponse response, SolrConfigMapping.Collection collection) {
		SolrConfigMapping.Fields fields = collection.endpointDescriptionFields();
		SolrConfigMapping.EndpointDescription config = collection.endpointDescription();
		return response.getResults().stream()
				.map(doc -> {
					Resource resource = endpointDescriptionObjectFactory.createResource();
					String pid = (String) doc.getFieldValue(fields.pidField());
					resource.setPid(pid);
					resource.setLandingPageURI((String) doc.getFieldValue(fields.landingPageUri()));
					Resource.Languages languages = new Resource.Languages();
					Collection<?> langs = doc.getFieldValues(fields.languages());
					if (langs != null && !langs.isEmpty()) {
						languages
								.getLanguage()
								.addAll(langs.stream().map(String::valueOf).toList());
					}
					resource.setLanguages(languages);
					List<SolrDocument> properties = doc.getChildDocuments();
					if (properties == null) {
						DiagnosticComplexType diag = new DiagnosticComplexType();
						diag.setMessage("no metadata for resource " + pid);
						diagnosticContext.add(diag);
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
										resource.getTitle().add(s);
									} else if (key.equals(config.descriptionKey())) {
										resource.getDescription().add(s);
									} else if (key.equals(config.authorKey())) {
										resource.getInstitution().add(s);
									} else {
										LOG.debugf("unknown resource property key: %s", key);
									}
								}
							}
						}
					}
					return resource;
				})
				.toList();
	}

	public SolrQuery getSolrQuery(SolrConfigMapping.Query config) {
		SolrQuery query = new SolrQuery();
		query.set("q", config.q());
		query.set("fl", config.fl());
		return query;
	}
}
