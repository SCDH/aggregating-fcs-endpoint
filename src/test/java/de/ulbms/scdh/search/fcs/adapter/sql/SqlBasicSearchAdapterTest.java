package de.ulbms.scdh.search.fcs.adapter.sql;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.adapter.sql.SqlQuerySpec;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import jakarta.xml.bind.JAXBException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SqlBasicSearchAdapterTest extends TestBase {

	@Mock
	SRUDiagnosticContext diagnosticContext;

	@Mock
	FcsHelper fcsHelper;

	@InjectMocks
	SqlBasicSearchAdapter queryBuilder;

	CQLQueryParser parser;

	@BeforeEach
	public void setup() throws JAXBException {
		parser = new CQLQueryParser(null, JAXBHelper.createJAXBContext().createUnmarshaller());
	}

	@Test
	public void testSingleWord() {
		when(fcsHelper.hasFcsContext()).thenReturn(false);
		String query = "Fischmarkt";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(TEST_CONFIG);
		SqlQuerySpec spec = queryBuilder.build(cql, config, 0, 100);
		assertEquals("u LIKE '%Fischmarkt%' ESCAPE '\\\\'", spec.whereClause());
	}

	@Test
	public void testAndWord() {
		when(fcsHelper.hasFcsContext()).thenReturn(false);
		String query = "Fischmarkt AND Kutter";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(TEST_CONFIG);
		SqlQuerySpec spec = queryBuilder.build(cql, config, 0, 100);
		assertEquals("(u LIKE '%Fischmarkt%' ESCAPE '\\\\' AND u LIKE '%Kutter%' ESCAPE '\\\\')", spec.whereClause());
	}

	@Test
	public void testWithFcsContext() {
		when(fcsHelper.hasFcsContext()).thenReturn(true);
		when(fcsHelper.getFcsContext()).thenReturn(List.of("resource1", "resource2"));
		String query = "Fischmarkt";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(TEST_CONFIG);
		SqlQuerySpec spec = queryBuilder.build(cql, config, 0, 100);
		assertEquals(
				"u LIKE '%Fischmarkt%' ESCAPE '\\\\' AND pid IN ( 'resource1' , 'resource2' )", spec.whereClause());
	}
}
