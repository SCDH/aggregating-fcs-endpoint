package de.ulbms.scdh.search.fcs.adapter.solr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.adapter.solr.TestBase;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import jakarta.xml.bind.JAXBException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SolrBasicSearchAdapterTest extends TestBase {

	@Mock
	SRUDiagnosticContext diagnosticContext;

	@Mock
	FcsHelper fcsHelper;

	SolrBasicSearchAdapter queryBuilder;

	CQLQueryParser parser;

	@BeforeEach
	public void setup() throws JAXBException {
		parser = new CQLQueryParser(null, JAXBHelper.createJAXBContext().createUnmarshaller());
		queryBuilder =
				new SolrBasicSearchAdapter(diagnosticContext, createTestSruConfig(BASIC_CONFIG_PROPERTIES), fcsHelper);
	}

	@Test
	public void testSingleWord() {
		String query = "Fischmarkt";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(collectionConfig.hitsField().q() + ":" + query, solrQuery.get("q"));
	}

	@Test
	public void testAndWord() {
		String query = "Fischmarkt AND Kutter";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(
				"( " + collectionConfig.hitsField().q() + ":Fischmarkt AND "
						+ collectionConfig.hitsField().q() + ":Kutter )",
				solrQuery.get("q"));
	}

	@Test
	public void testOrWord() {
		String query = "Fischmarkt OR Kutter";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(
				"( " + collectionConfig.hitsField().q() + ":Fischmarkt OR "
						+ collectionConfig.hitsField().q() + ":Kutter )",
				solrQuery.get("q"));
	}

	@Disabled
	@Test
	public void testSingleNotWord() {
		String query = "NOT Fischmarkt";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(collectionConfig.hitsField().q() + ":NOT " + query, solrQuery.get("q"));
	}

	@Test
	public void testComplexWord() {
		String query = "(Fischmarkt OR Kutter) AND Panzerkreuzer";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(
				"( ( " + collectionConfig.hitsField().q() + ":Fischmarkt OR "
						+ collectionConfig.hitsField().q() + ":Kutter ) AND "
						+ collectionConfig.hitsField().q() + ":Panzerkreuzer )",
				solrQuery.get("q"));
	}

	@Test
	public void testComplexNotWord() {
		String query = "(Fischmarkt OR Kutter) AND NOT Panzerkreuzer";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		AtomicReference<SolrQuery> solrQuery = new AtomicReference<>();
		assertDoesNotThrow(() -> solrQuery.set(queryBuilder.build(cql, collectionConfig, 0, 100)));
		assertEquals(
				"( ( " + collectionConfig.hitsField().q() + ":Fischmarkt OR "
						+ collectionConfig.hitsField().q() + ":Kutter ) AND "
						+ collectionConfig.hitsField().q() + ":NOT Panzerkreuzer )",
				solrQuery.get().get("q"));
	}

	@Test
	public void testSingleWordWithContext() {
		when(fcsHelper.hasFcsContext()).thenReturn(true);
		when(fcsHelper.getFcsContext()).thenReturn(List.of("pid1"));
		String query = "Fischmarkt";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(
				collectionConfig.hitsFields().pidAndAncestors() + ":pid1 AND "
						+ collectionConfig.hitsField().q() + ":" + query,
				solrQuery.get("q"));
	}

	@Test
	public void testSingleWordWithContextMulti() {
		when(fcsHelper.hasFcsContext()).thenReturn(true);
		when(fcsHelper.getFcsContext()).thenReturn(List.of("pid1", "pid2"));
		String query = "Fischmarkt";
		SolrConfigMapping.Collection collectionConfig =
				createTestCollectionConfig(Map.of("test.collection.resources", "u"));
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SolrQuery solrQuery = queryBuilder.build(cql, collectionConfig, 0, 100);
		assertEquals(
				"( " + collectionConfig.hitsFields().pidAndAncestors()
						+ ":pid1 OR "
						+ collectionConfig.hitsFields().pidAndAncestors() + ":pid2 ) AND "
						+ collectionConfig.hitsField().q()
						+ ":" + query,
				solrQuery.get("q"));
	}
}
