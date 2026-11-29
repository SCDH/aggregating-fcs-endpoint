package de.ulbms.scdh.search.fcs.adapter.sql;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.adapter.sql.SqlQuerySpec;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import jakarta.xml.bind.JAXBException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class SqlBasicSearchAdapterTest extends TestBase {

	SRUDiagnosticContext diagnosticContext;
	CQLQueryParser parser;

	@BeforeEach
	public void setup() throws JAXBException {
		diagnosticContext = new SRUDiagnosticContext();
		parser = new CQLQueryParser(null, JAXBHelper.createJAXBContext().createUnmarshaller());
	}

	@Test
	public void testSingleWord() {
		String query = "Fischmarkt";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(TEST_CONFIG);
		SqlBasicSearchAdapter adapter = new SqlBasicSearchAdapter(diagnosticContext);
		SqlQuerySpec spec = adapter.build(cql, config);
		assertEquals("u LIKE '%Fischmarkt%' ESCAPE '\\\\'", spec.whereClause());
	}

	@Test
	public void testAndWord() {
		String query = "Fischmarkt AND Kutter";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(TEST_CONFIG);
		SqlBasicSearchAdapter adapter = new SqlBasicSearchAdapter(diagnosticContext);
		SqlQuerySpec spec = adapter.build(cql, config);
		assertEquals("(u LIKE '%Fischmarkt%' ESCAPE '\\\\' AND u LIKE '%Kutter%' ESCAPE '\\\\')", spec.whereClause());
	}
}
