package de.ulbms.scdh.search.fcs.adapter.solr;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.fcs.adapter.HitsHighlighter;
import de.ulbms.scdh.search.fcs.model.hits.Result;
import de.ulbms.scdh.search.fcs.model.resource.DataViewType;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.HighlighterBase;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.adapter.solr.TestBase;
import de.ulbms.scdh.search.sru.adapter.solr.TestHelper;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocumentList;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// @ExtendWith(MockitoExtension.class)
public class SolrHitsTest extends TestBase {

	SolrHits dataview;

	// @Mock
	CQLQueryParser.CQLQuery query;

	CQLQueryParser queryParser;

	@BeforeEach
	public void setup() throws JAXBException {
		Configuration config = createTestSruConfig(Map.of("search-retrieve.search-retrieve.max-characters", "50"));
		HighlighterBase<Result> highlighter = new HitsHighlighter(config);
		dataview =
				new SolrHits(JAXBHelper.createJAXBContext(), createTestSruConfig(BASIC_CONFIG_PROPERTIES), highlighter);
		queryParser = new CQLQueryParser(null, null);
		query = (CQLQueryParser.CQLQuery) queryParser.parse("2.0", "bla");
	}

	@Test
	public void testWithDocWithHighlighting() {
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", TestHelper.mockedDocs());
		responsePayload.add("highlighting", TestHelper.mockHighlighting());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(
				() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig, null)));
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
				"dio.project-1",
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
		assertInstanceOf(Result.class, dataView.getAny());
		if (dataView.getAny() instanceof Result result) {
			assertEquals(
					1,
					result.getContent().stream()
							.filter(i -> i instanceof JAXBElement<?>)
							.toList()
							.size(),
					"has a <hits:Hit> element");
			assertEquals(
					List.of("Hit"),
					result.getContent().stream()
							.filter(i -> i instanceof JAXBElement<?>)
							.map(t -> ((JAXBElement<?>) t).getName().getLocalPart())
							.toList(),
					"has a <hits:Hit> element");
			assertEquals(
					1,
					result.getContent().stream()
							.filter(i -> i instanceof String)
							.filter(s -> ((String) s).endsWith("gefunden."))
							.toList()
							.size(),
					"is truncated");
		}
	}

	@Test
	public void testWithDocWithoutHighlighting() {
		query = (CQLQueryParser.CQLQuery) queryParser.parse("2.0", "Platte");
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", TestHelper.mockedDocs());
		// responsePayload.add("highlighting", TestHelper.mockHighlighting());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(
				() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig, query)));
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
				"dio.project-1",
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
		assertInstanceOf(Result.class, dataView.getAny());
		if (dataView.getAny() instanceof Result result) {
			assertEquals(
					1,
					result.getContent().stream()
							.filter(i -> i instanceof JAXBElement<?>)
							.toList()
							.size(),
					"has no <hits:Hit> element");
			assertEquals(
					1,
					result.getContent().stream()
							.filter(i -> i instanceof String)
							.filter(s -> ((String) s).contains("Juni"))
							.toList()
							.size(),
					"has post-term words");
			assertEquals(
					0,
					result.getContent().stream()
							.filter(i -> i instanceof String)
							.filter(s -> ((String) s).contains("fehlt"))
							.toList()
							.size(),
					"is truncated");
		} else {
			assertEquals(0, 1, "missing result element");
		}
	}

	@Test
	public void testWithDocWithoutHighlightingAndWithoutMatch() {
		// non-matching term 'bla' in query
		query = (CQLQueryParser.CQLQuery) queryParser.parse("2.0", "bla");
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", TestHelper.mockedDocs());
		// responsePayload.add("highlighting", TestHelper.mockHighlighting());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(
				() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig, query)));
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
				"dio.project-1",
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
		assertInstanceOf(Result.class, dataView.getAny());
		if (dataView.getAny() instanceof Result result) {
			assertEquals(
					0,
					result.getContent().stream()
							.filter(i -> i instanceof JAXBElement<?>)
							.toList()
							.size(),
					"has no <hits:Hit> element");
			assertEquals(
					0,
					result.getContent().stream()
							.filter(i -> i instanceof String)
							.filter(s -> ((String) s).endsWith("gefunden."))
							.toList()
							.size(),
					"is not truncated after the first sentence");
		}
	}

	@Test
	public void testEmpty() {
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", new SolrDocumentList());
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(
				() -> batch.set(dataview.toBatch(new QueryResponse(responsePayload), collectionConfig, null)));
		assertEquals(0, batch.get().totalHits());
		assertEquals(0, batch.get().records().size());
	}
}
