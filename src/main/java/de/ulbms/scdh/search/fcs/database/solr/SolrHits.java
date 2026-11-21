package de.ulbms.scdh.search.fcs.database.solr;

import de.ulbms.scdh.search.fcs.model.hits.Result;
import de.ulbms.scdh.search.fcs.model.resource.DataViewType;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import de.ulbms.scdh.search.sru.model.response.StringOrXmlFragmentDefinition;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;

/**
 * The {@link SolrHits} bean is a <code>application/x-clarin-fcs-hits+xml</code> {@link DataView} for
 * Solr query responses.
 */
@ApplicationScoped
public class SolrHits implements DataView<QueryResponse, SolrConfigMapping.Collection> {

	@Override
	public String identifier() {
		return Constants.NS_HITS;
	}

	@Override
	public Class<QueryResponse> forInput() {
		return QueryResponse.class;
	}

	de.ulbms.scdh.search.fcs.model.resource.ObjectFactory fcsResourceFactory =
			new de.ulbms.scdh.search.fcs.model.resource.ObjectFactory();

	de.ulbms.scdh.search.fcs.model.hits.ObjectFactory fcsHitsFactory =
			new de.ulbms.scdh.search.fcs.model.hits.ObjectFactory();

	@Override
	public SearchBatch toXml(QueryResponse response, SolrConfigMapping.Collection configuration) {
		SolrConfigMapping.Fields fields = configuration.hitsFields();
		List<RecordDefinition> records = new ArrayList<>();
		for (SolrDocument doc : response.getResults()) {
			RecordDefinition record = new RecordDefinition();
			records.add(record);
			record.setRecordSchema(Constants.CLARIN_FCS_RECORD_SCHEMA);
			record.setRecordXMLEscaping(RecordXMLEscapingDefinition.XML);
			String pid = (String) doc.getFieldValue(fields.pidField());

			ResourceType resource = new ResourceType();
			resource.setPid(pid);
			ResourceType.ResourceFragment fragment = new ResourceType.ResourceFragment();
			resource.getResourceFragment().add(fragment);

			// get highlighted results or fall back to simple document field
			List<String> highlighted;
			try {
				highlighted = response.getHighlighting().get(pid).get(fields.content());
			} catch (Exception e) {
				highlighted = doc.getFieldValues(fields.content()).stream()
						.map(String::valueOf)
						.toList();
			}
			// the content field may be a multi values field
			for (String hit : highlighted) {
				DataViewType dataView = new DataViewType();
				fragment.getDataView().add(dataView);
				dataView.setType(Constants.MIMETYPE_HITS);
				Result result = new Result();
				result.getContent().add(fcsHitsFactory.createResultHit(hit));
				dataView.setAny(result);
			}

			StringOrXmlFragmentDefinition r = new StringOrXmlFragmentDefinition();
			r.getContent().add(fcsResourceFactory.createResource(resource));
			record.setRecordData(r);
		}
		return new SearchBatch(null, response.getResults().getNumFound(), records);
	}
}
