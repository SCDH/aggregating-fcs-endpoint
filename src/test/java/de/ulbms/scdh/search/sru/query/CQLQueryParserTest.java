package de.ulbms.scdh.search.sru.query;

import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.sru.JAXBHelper;
import de.ulbms.scdh.search.sru.operations.SearchRetrieve;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.z3950.zing.cql.CQLBooleanNode;
import org.z3950.zing.cql.CQLNode;
import org.z3950.zing.cql.CQLTermNode;

@ExtendWith(MockitoExtension.class)
public class CQLQueryParserTest {

	@Mock
	SearchRetrieve searchRetrieve;

	Unmarshaller unmarshaller;

	CQLQueryParser parser;

	@BeforeEach
	public void setup() throws JAXBException {
		unmarshaller = JAXBHelper.createJAXBContext().createUnmarshaller();
		parser = new CQLQueryParser(searchRetrieve, unmarshaller);
	}

	@Test
	public void testSimpleTerm() {
		String q = "hello";
		String version = "2.0";
		AtomicReference<Query<CQLNode>> query = new AtomicReference<>();
		assertDoesNotThrow(() -> query.set(parser.parse(version, q)));
		assertInstanceOf(CQLTermNode.class, query.get().parsedQuery());
		assertEquals(List.of("hello"), query.get().terms());
	}

	@Test
	public void testAnd() {
		String q = "hello AND bye";
		String version = "2.0";
		AtomicReference<Query<CQLNode>> query = new AtomicReference<>();
		assertDoesNotThrow(() -> query.set(parser.parse(version, q)));
		assertInstanceOf(CQLBooleanNode.class, query.get().parsedQuery());
		assertEquals(List.of("hello", "bye"), query.get().terms());
	}

	@Test
	public void testOr() {
		String q = "hello OR bye";
		String version = "2.0";
		AtomicReference<Query<CQLNode>> query = new AtomicReference<>();
		assertDoesNotThrow(() -> query.set(parser.parse(version, q)));
		assertInstanceOf(CQLBooleanNode.class, query.get().parsedQuery());
		assertEquals(List.of("hello", "bye"), query.get().terms());
	}
}
