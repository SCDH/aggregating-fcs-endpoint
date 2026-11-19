package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.*;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.tuples.Tuple2;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import java.util.Collection;
import java.util.List;
import javax.naming.InterruptedNamingException;
import org.apache.solr.client.solrj.request.QueryRequest;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.util.NamedList;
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

	@Inject
	SolrQueryAdapter queryAdapter;

	ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Uni<List<Resource>> getAsync() {
		// 1. trigger requests against each Solr
		List<Uni<Tuple2<NamedList<Object>, SolrConfigMapping.Collection>>> unis =
				clients.getEndpointDescriptionSources().stream()
						.map(target -> {
							QueryRequest request = new QueryRequest(queryAdapter.get(
									target.config().endpointDescription().query()));
							return Uni.createFrom()
									.completionStage(() -> target.client()
											.requestAsync(
													request, target.config().name()))
									.emitOn(managedExecutor)
									.map(r -> Tuple2.of(r, target.config()));
						})
						.toList();
		// 2. handling of edge cases
		if (unis.isEmpty()) {
			LOG.debug("no dynamic endpoint descriptions from Solr");
			return Uni.createFrom().item(List.of());
		}
		// 3. combine all Unis concurrently and flatten the results
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(r -> (Tuple2<NamedList<Object>, SolrConfigMapping.Collection>) r)
						.map(t -> t.mapItem1(QueryResponse::new))
						.map(t -> transformResponse(t.getItem1(), t.getItem2()))
						.flatMap(List::stream)
						.toList());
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
}
