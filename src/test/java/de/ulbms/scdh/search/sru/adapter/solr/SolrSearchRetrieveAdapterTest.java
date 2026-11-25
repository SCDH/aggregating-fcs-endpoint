package de.ulbms.scdh.search.sru.adapter.solr;

import static de.ulbms.scdh.search.sru.JAXBHelper.createJAXBContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.fcs.database.solr.SolrHits;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.helpers.test.AssertSubscriber;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SolrSearchRetrieveAdapterTest {

	private static final Logger LOG = Logger.getLogger(SolrSearchRetrieveAdapterTest.class);

	@Mock
	SolrClientRegistry clientRegistry;

	@Mock
	private HttpSolrClient client;

	@Mock
	private QueryResponse response;

	@Mock
	SolrConfigMapping.Collection collectionConfig;

	@InjectMocks
	private SolrSearchRetrieveAdapter adapter;

	ManagedExecutor executor;

	@BeforeEach
	public void setupExecutor() {
		executor = ManagedExecutor.builder().maxAsync(4).build();
	}

	@Test
	void testSearch() throws Exception {
		collectionConfig = createTestCollectionConfig(Map.of("test.collection.resources", "collection"));
		// construct real ResourceTarget from mocks
		SolrClientRegistry.ResourceTarget resourceTarget =
				new SolrClientRegistry.ResourceTarget(client, collectionConfig);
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

		Configuration sruConfig = createTestSruConfig(Map.of(
				"search-retrieve.server.database",
				"labase",
				"search-retrieve.sru.record-schema",
				"http://explain.z3950.org/dtd/2.0/",
				"search-retrieve.sru.version",
				"2.0"));
		LOG.debugf("sruConfig constructed: %s", sruConfig.searchRetrieve().highlighting());
		SolrHits hits = new SolrHits(createJAXBContext(), sruConfig);
		adapter.dataViews = List.of(hits);
		SRUDiagnosticContext diagnosticContext = new SRUDiagnosticContext();
		adapter.queryBuilders = List.of(new SolrCqlAdapter(diagnosticContext, sruConfig));
		adapter.managedExecutor = executor;

		// make and parse a Query
		CQLQueryParser parser = new CQLQueryParser(null, createJAXBContext().createUnmarshaller());
		var query = parser.parse("2.0", "Fischmarkt");

		// pass it to the handler bean under test
		assertDoesNotThrow(() -> adapter.searchRetrieve(query));
		var result = adapter.searchRetrieve(query);
		assertNotNull(result);
		assertInstanceOf(Multi.class, result);

		// run Mutiny pipeline
		AssertSubscriber<SearchBatch> subscriber =
				adapter.searchRetrieve(query).subscribe().withSubscriber(AssertSubscriber.create(Long.MAX_VALUE));
		List<SearchBatch> batches = subscriber.awaitCompletion().getItems();
		assertEquals(0, diagnosticContext.getDiagnostics().size());
		assertEquals(1, batches.size());
	}

	private SolrConfigMapping.Collection createTestCollectionConfig(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(SolrConfigMapping.Collection.class, "test.collection")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(SolrConfigMapping.Collection.class, "test.collection");
	}

	private Configuration createTestSruConfig(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(Configuration.class, "search-retrieve")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(Configuration.class, "search-retrieve");
	}
}
