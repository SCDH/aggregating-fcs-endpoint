package de.ulbms.scdh.search.fcs.adapter.solr;

import de.ulbms.scdh.search.fcs.adapter.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.adapter.ExplainBatch;
import de.ulbms.scdh.search.fcs.model.endpoint.*;
import de.ulbms.scdh.search.sru.DataViewLookup;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.solr.SolrClientRegistry;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.adapter.solr.SolrDiagnosticMapper;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeoutException;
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
@ApplicationScoped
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
	DataViewLookup dataViewLookup;

	@Inject
	Instance<DataView<QueryResponse, SolrConfigMapping.Collection>> dataViews;

	ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Multi<ExplainBatch> getAsync() {
		LOG.debugf(
				"getting endpoint descriptions from %s Solr backends",
				clients.getEndpointDescriptionSources().size());
		return Multi.createFrom()
				.iterable(clients.getEndpointDescriptionSources())
				// starts in parallel a Uni pipeline for each resource target
				.onItem()
				.transformToUniAndMerge(this::executeSingle);
	}

	private Uni<ExplainBatch> executeSingle(SolrClientRegistry.ResourceTarget target) {
		QueryRequest request = new QueryRequest(
				getSolrQuery(target.config().endpointDescription().query()));
		return Uni.createFrom()
				.completionStage(() ->
						target.backend().requestAsync(request, target.config().name()))
				.emitOn(managedExecutor)
				.ifNoItem()
				.after(Duration.ofMillis(target.config().timeout()))
				.failWith(TimeoutException::new)
				.map(QueryResponse::new)
				.map(r -> transformResponse(r, target))
				.onFailure()
				.recoverWithItem(e -> {
					diagnosticContext.addAll(diagnosticMapper.map(target.name(), e));
					return new ExplainBatch(target.name(), Set.of(), List.of(), Optional.of(e));
				});
	}

	protected ExplainBatch transformResponse(QueryResponse response, SolrClientRegistry.ResourceTarget target) {
		SolrConfigMapping.Fields fields = target.config().endpointDescriptionFields();
		SolrConfigMapping.EndpointDescription config = target.config().endpointDescription();
		Set<String> pids = new HashSet<>();
		LOG.debugf("found &s resources on backend %s", response.getResults().getNumFound(), target.name());
		List<Resource> resources = response.getResults().stream()
				.map(doc -> {
					Resource resource = endpointDescriptionObjectFactory.createResource();
					String pid = (String) doc.getFieldValue(fields.pidField());
					pids.add(pid);
					resource.setPid(pid);
					resource.setAvailableDataViews(availableDataViews());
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
		return new ExplainBatch(target.name(), pids, resources, Optional.empty());
	}

	public SolrQuery getSolrQuery(SolrConfigMapping.Query config) {
		SolrQuery query = new SolrQuery();
		query.set("q", config.q());
		query.set("fl", config.fl());
		return query;
	}

	private Resource.AvailableDataViews availableDataViews() {
		Resource.AvailableDataViews dvs = new Resource.AvailableDataViews();
		for (var dataView : dataViews) {
			Optional<EndpointDescription.SupportedDataViews.SupportedDataView> dv =
					dataViewLookup.getSupportedDataView(dataView.identifier());
			dv.ifPresent(supportedDataView -> dvs.getRef().add(supportedDataView));
		}
		return dvs;
	}
}
