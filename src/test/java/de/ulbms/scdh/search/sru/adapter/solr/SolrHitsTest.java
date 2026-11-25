package de.ulbms.scdh.search.sru.adapter.solr;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.fcs.database.solr.SolrHits;
import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SearchBatch;
import jakarta.xml.bind.JAXBException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;
import org.junit.jupiter.api.Disabled;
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
		assertDoesNotThrow(() -> batch.set(dataview.toXml(new QueryResponse(responsePayload), collectionConfig)));
		assertEquals(1, batch.get().totalHits());
	}

	@Disabled
	@Test
	public void testEmpty() throws JAXBException {
		SolrHits dataview = new SolrHits(JAXBHelper.createJAXBContext(), createTestSruConfig(BASIC_CONFIG_PROPERTIES));
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		AtomicReference<SearchBatch> batch = new AtomicReference<>();
		assertDoesNotThrow(() -> batch.set(dataview.toXml(new QueryResponse(), collectionConfig)));
		assertEquals(1, batch.get().totalHits());
	}
}
