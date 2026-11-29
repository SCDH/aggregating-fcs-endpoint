package de.ulbms.scdh.search.fcs.adapter.solr;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.fcs.model.resource.DataViewType;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.adapter.solr.TestBase;
import de.ulbms.scdh.search.sru.adapter.solr.TestHelper;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocumentList;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;
import org.junit.jupiter.api.Test;

public class SolrHitsTest extends TestBase {

	@Test
	public void testWithDoc() throws JAXBException {
		SolrHits dataview = new SolrHits(JAXBHelper.createJAXBContext(), createTestSruConfig(BASIC_CONFIG_PROPERTIES));
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", TestHelper.mockedDocs());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig)));
		assertEquals(1, batch.get().totalHits());
		assertEquals(1, batch.get().records().size());
		assertInstanceOf(RecordDefinition.class, batch.get().records().getFirst());
		assertEquals(
				RecordXMLEscapingDefinition.XML,
				batch.get().records().getFirst().getRecordXMLEscaping());
		assertEquals(
				Constants.CLARIN_FCS_RECORD_SCHEMA,
				batch.get().records().getFirst().getRecordSchema());
		assertInstanceOf(
				JAXBElement.class,
				batch.get().records().getFirst().getRecordData().getContent().getFirst());
		assertInstanceOf(
				ResourceType.class,
				((JAXBElement<?>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue());
		assertEquals(
				"dio.project-1.article-13.setion-182.item-280",
				((JAXBElement<ResourceType>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue()
						.getPid());
		assertEquals(
				"https://dio.de/280/",
				((JAXBElement<ResourceType>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue()
						.getRef());
		assertEquals(
				0,
				((JAXBElement<ResourceType>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue()
						.getDataView()
						.size());
		assertEquals(
				1,
				((JAXBElement<ResourceType>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue()
						.getResourceFragment()
						.size());
		assertInstanceOf(
				ResourceType.ResourceFragment.class,
				((JAXBElement<ResourceType>) batch.get()
								.records()
								.getFirst()
								.getRecordData()
								.getContent()
								.getFirst())
						.getValue()
						.getResourceFragment()
						.getFirst());
		// DataView is nested in ResourceFragement
		DataViewType dataView = ((JAXBElement<ResourceType>) batch.get()
						.records()
						.getFirst()
						.getRecordData()
						.getContent()
						.getFirst())
				.getValue()
				.getResourceFragment()
				.getFirst()
				.getDataView()
				.getFirst();
		assertEquals(Constants.MIMETYPE_HITS, dataView.getType());
	}

	@Test
	public void testEmpty() throws JAXBException {
		SolrHits dataview = new SolrHits(JAXBHelper.createJAXBContext(), createTestSruConfig(BASIC_CONFIG_PROPERTIES));
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", new SolrDocumentList());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig)));
		assertEquals(0, batch.get().totalHits());
		assertEquals(0, batch.get().records().size());
	}
}
