package de.ulbms.scdh.search.fcs.adapter.solr;

import de.ulbms.scdh.search.fcs.model.hits.Result;
import de.ulbms.scdh.search.fcs.model.resource.DataViewType;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.Highlighter;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import de.ulbms.scdh.search.sru.model.response.StringOrXmlFragmentDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.xml.bind.*;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.jboss.logging.Logger;

/**
 * The {@link SolrHits} bean is a <code>application/x-clarin-fcs-hits+xml</code> {@link DataView} for
 * Solr query responses.
 */
@ApplicationScoped
public class SolrHits implements DataView<QueryResponse, SolrConfigMapping.Collection> {

	public static final String ID_FIELD = "id";

	private static final Logger LOG = Logger.getLogger(SolrHits.class);

	private final JAXBContext jaxbContext;
	private final Configuration sruConfig;
	private final Highlighter<Result> highlighter;

	public SolrHits(JAXBContext jaxbContext, Configuration sruConfig, Highlighter<Result> highlighter) {
		this.jaxbContext = jaxbContext;
		this.sruConfig = sruConfig;
		this.highlighter = highlighter;
	}

	@Override
	public String uri() {
		return Constants.NS_HITS;
	}

	@Override
	public String identifier() {
		return Constants.XML_PREFIX_HITS;
	}

	@Override
	public String type() {
		return Constants.MIMETYPE_HITS;
	}

	@Override
	public Class<QueryResponse> forInput() {
		return QueryResponse.class;
	}

	de.ulbms.scdh.search.fcs.model.resource.ObjectFactory fcsResourceFactory =
			new de.ulbms.scdh.search.fcs.model.resource.ObjectFactory();

	@Override
	public SearchBatch toBatch(QueryResponse response, SolrConfigMapping.Collection configuration, Query<?> query) {
		return new SearchBatch("solr", response.getResults().getNumFound(), toXml(response, configuration, query));
	}

	@Override
	public List<RecordDefinition> toXml(
			QueryResponse response, SolrConfigMapping.Collection configuration, Query<?> query) {
		SolrConfigMapping.Fields fields = configuration.hitsFields();
		List<RecordDefinition> records = new ArrayList<>();
		// Making a new marshaller from the JAXB Context is in-expensive. It's threadsafe to re-use it in a local loop.
		Unmarshaller unmarshaller = null;
		if (sruConfig.searchRetrieve().highlighting()) {
			try {
				unmarshaller = jaxbContext.createUnmarshaller();
			} catch (Exception ignore) {
			}
		}
		// make XML from each returned doc
		for (SolrDocument doc : response.getResults()) {
			RecordDefinition record = new RecordDefinition();
			records.add(record);
			record.setRecordSchema(Constants.CLARIN_FCS_RECORD_SCHEMA);
			record.setRecordXMLEscaping(RecordXMLEscapingDefinition.XML);
			String id = (String) doc.getFieldValue(ID_FIELD);
			String pid = (String) doc.getFieldValue(fields.pidField());
			ResourceType resource = new ResourceType();
			resource.setPid(pid);
			resource.setRef((String) doc.getFieldValue(fields.landingPageUri()));
			ResourceType.ResourceFragment fragment = new ResourceType.ResourceFragment();
			resource.getResourceFragment().add(fragment);

			// get highlighted results or fall back to simple document field
			if (sruConfig.searchRetrieve().highlighting()
					&& unmarshaller != null
					&& response.getHighlighting() != null
					&& response.getHighlighting().containsKey(id)) {
				for (String highlighted : response.getHighlighting().get(id).get(fields.content())) {
					DataViewType dataView = new DataViewType();
					fragment.getDataView().add(dataView);
					dataView.setType(Constants.MIMETYPE_HITS);
					String wrapped = "<hits:Result xmlns:hits='http://clarin.eu/fcs/dataview/hits'>" + highlighted
							+ "</hits:Result>";
					try {
						var result = (Result) unmarshaller.unmarshal(new StringReader(wrapped));
						dataView.setAny(result);
					} catch (JAXBException e) {
						LOG.errorf("unmarshalling failed: %s input: %s", e.getMessage(), wrapped);
						// result is escaped!
						Result result = new Result();
						result.getContent().add(highlighted);
						dataView.setAny(result);
					}
				}
			} else {
				for (String hit : doc.getFieldValues(fields.content()).stream()
						.map(String::valueOf)
						.toList()) {
					DataViewType dataView = new DataViewType();
					dataView.setType(Constants.MIMETYPE_HITS);
					Result result = highlighter.highlight(hit, query);
					dataView.setAny(result);
					fragment.getDataView().add(dataView);
				}
			}

			StringOrXmlFragmentDefinition r = new StringOrXmlFragmentDefinition();
			r.getContent().add(fcsResourceFactory.createResource(resource));
			record.setRecordData(r);
		}
		return records;
	}
}
