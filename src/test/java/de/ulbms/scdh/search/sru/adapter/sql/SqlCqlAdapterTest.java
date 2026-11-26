package de.ulbms.scdh.search.sru.adapter.sql;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import jakarta.xml.bind.JAXBException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class SqlCqlAdapterTest extends TestBase {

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
		SqlConfigMapping.Backend config = createTestBackends(Map.of(
				"test.sql-backend.basic-search.column",
				"u",
				"test.sql-backend.basic-search.select",
				"u, id",
				"test.sql-backend.basic-search.table",
				" yet "));
		SqlCqlAdapter adapter = new SqlCqlAdapter(diagnosticContext);
		SqlQuerySpec spec = adapter.build(cql, config);
		assertEquals("u LIKE ? ESCAPE '\\\\'", spec.whereClause());
		assertEquals(List.of("%Fischmarkt\\%"), spec.parameters());
		assertEquals(2, spec.nextWildcard());
	}

	@Test
	public void testAndWord() {
		String query = "Fischmarkt AND Kutter";
		CQLQueryParser.CQLQuery cql = (CQLQueryParser.CQLQuery) parser.parse("2.0", query);
		SqlConfigMapping.Backend config = createTestBackends(Map.of(
				"test.sql-backend.basic-search.column",
				"u",
				"test.sql-backend.basic-search.select",
				"u, id",
				"test.sql-backend.basic-search.table",
				" yet "));
		SqlCqlAdapter adapter = new SqlCqlAdapter(diagnosticContext);
		SqlQuerySpec spec = adapter.build(cql, config);
		assertEquals("(u LIKE ? ESCAPE '\\\\' AND u LIKE ? ESCAPE '\\\\')", spec.whereClause());
		assertEquals(List.of("%Fischmarkt\\%", "%Kutter\\%"), spec.parameters());
		assertEquals(3, spec.nextWildcard());
	}
}
