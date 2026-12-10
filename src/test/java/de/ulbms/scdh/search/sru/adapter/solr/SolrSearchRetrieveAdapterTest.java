package de.ulbms.scdh.search.sru.adapter.solr;

import static de.ulbms.scdh.search.sru.JAXBHelper.createJAXBContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.fcs.adapter.HitsHighlighter;
import de.ulbms.scdh.search.fcs.adapter.solr.SolrBasicSearchAdapter;
import de.ulbms.scdh.search.fcs.adapter.solr.SolrHits;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.helpers.test.AssertSubscriber;
import jakarta.xml.bind.JAXBException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.jboss.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SolrSearchRetrieveAdapterTest extends TestBase {

	private static final Logger LOG = Logger.getLogger(SolrSearchRetrieveAdapterTest.class);

	@Mock
	SolrClientRegistry clientRegistry;

	@Mock
	private HttpSolrClient client;

	@Mock
	private QueryResponse response;

	@Mock
	SolrConfigMapping.Collection collectionConfig;

	@Mock
	FcsHelper fcsHelper;

	@Mock
	SRUDiagnosticContext diagnosticContext;

	@Mock
	HitsHighlighter highlighter;

	// @InjectMocks // see @BeforeEach
	private SolrSearchRetrieveAdapter adapter;

	ManagedExecutor executor;

	@BeforeEach
	public void setupExecutor() throws JAXBException {
		executor = ManagedExecutor.builder().maxAsync(4).build();

		Configuration sruConfig = createTestSruConfig(Map.of(
				"search-retrieve.server.database",
				"labase",
				"search-retrieve.sru.record-schema",
				"http://explain.z3950.org/dtd/2.0/",
				"search-retrieve.sru.version",
				"2.0"));
		LOG.debugf("sruConfig constructed: %s", sruConfig.searchRetrieve().highlighting());
		SolrHits hits = new SolrHits(createJAXBContext(), sruConfig, highlighter);
		adapter = new SolrSearchRetrieveAdapter();
		adapter.dataViews = List.of(hits);
		adapter.queryBuilders = List.of(new SolrBasicSearchAdapter(diagnosticContext, sruConfig, fcsHelper));
		adapter.managedExecutor = executor;
		adapter.clients = clientRegistry;
	}

	@Test
	void testSearch() throws Exception {
		// define FcsHelper behavior
		when(fcsHelper.hasFcsContext()).thenReturn(false);
		collectionConfig = createTestCollectionConfig(Map.of("test.collection.resources", "collection"));
		String clientName = "solr";
		// construct real ResourceTarget from mocks
		SolrClientRegistry.ResourceTarget resourceTarget =
				new SolrClientRegistry.ResourceTarget(client, collectionConfig, clientName);
		// define registry behavior
		when(clientRegistry.getEndpointDescriptionSources()).thenReturn(List.of(resourceTarget));

		// define Solr behavior
		//// Mockito complains about non-required behavior mocking:
		// when(response.getResults()).thenReturn(TestHelper.mockedDocs());
		// when(client.query(any(SolrQuery.class))).thenReturn(response);
		NamedList<Object> responsePayload = new SimpleOrderedMap<>();
		responsePayload.add("response", TestHelper.mockedDocs());
		when(client.requestAsync(any(SolrRequest.class), any()))
				// .thenThrow(new RuntimeException("pavian"))
				// .thenCallRealMethod(LOG.debugf("hello"))
				.thenReturn(CompletableFuture.completedFuture(responsePayload));

		// make and parse a Query
		CQLQueryParser parser = new CQLQueryParser(null, createJAXBContext().createUnmarshaller());
		var query = parser.parse("2.0", "Fischmarkt");

		// pass it to the handler bean under test
		assertDoesNotThrow(() -> adapter.searchRetrieve(query, 0, 100));
		var result = adapter.searchRetrieve(query, 0, 100);
		assertNotNull(result);
		assertInstanceOf(Multi.class, result);

		// run Mutiny pipeline
		AssertSubscriber<SearchBatch> subscriber = adapter.searchRetrieve(query, 0, 100)
				.subscribe()
				.withSubscriber(AssertSubscriber.create(Long.MAX_VALUE));
		List<SearchBatch> batches = subscriber.awaitCompletion().getItems();
		assertEquals(0, diagnosticContext.getDiagnostics().size());
		assertEquals(1, batches.size());
	}
}
