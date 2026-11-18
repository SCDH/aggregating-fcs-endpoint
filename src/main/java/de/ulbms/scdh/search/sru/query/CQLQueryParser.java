package de.ulbms.scdh.search.sru.query;

import de.ulbms.scdh.search.sru.model.response.EchoedSearchRetrieveRequestDefinition;
import de.ulbms.scdh.search.sru.model.xcql.SearchClauseDefinition;
import de.ulbms.scdh.search.sru.model.xcql.TripleDefinition;
import de.ulbms.scdh.search.sru.model.xcql.XcqlDefinition;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.jboss.logging.Logger;
import org.z3950.zing.cql.CQLNode;
import org.z3950.zing.cql.CQLParseException;
import org.z3950.zing.cql.CQLParser;

/**
 * A {@link QueryParser} implementation for CQL queries. It is based on the {@link CQLParser}.
 */
@Singleton
public class CQLQueryParser implements QueryParser<CQLNode> {

	private static final Logger LOG = Logger.getLogger(CQLQueryParser.class);

	public static final String CQL_QUERY_TYPE = "cql";

	@Inject
	Unmarshaller unmarshaller;

	@Override
	public String getQueryType() {
		return CQL_QUERY_TYPE;
	}

	@Override
	public Query<CQLNode> parse(String version, String query) {
		if (query == null) {
			LOG.errorf("empty cql query");
			throw new ParserException("empty cql query");
		}
		// TODO: evaluate version
		int compat = CQLParser.V1POINT2;
		org.z3950.zing.cql.CQLParser parser = new org.z3950.zing.cql.CQLParser(compat);
		try {
			CQLNode parsed = parser.parse(query);
			return new CQLQuery(query, parsed, version, parseXcql(parsed, query));
		} catch (CQLParseException e) {
			LOG.errorf("bad cql query: %s", e.getMessage());
			throw new ParserException(e.getMessage());
		} catch (IOException e) {
			LOG.errorf("failed to parse cql query: %s", e.getMessage());
			throw new ParserException(e.getMessage());
		}
	}

	protected TripleDefinition parseXcql(CQLNode node, String query) {
		LOG.infof("xcql: %s", node.toXCQL());
		TripleDefinition triple = new TripleDefinition();

		// CQLNode provides a XCQL representation, that is used.
		// But the XML has to by fixed by adding namespaces.
		String xcql = node.toXCQL();
		xcql = xcql.replaceFirst(">", " xmlns=\"http://docs.oasis-open.org/ns/search-ws/xcql\">");
		SearchClauseDefinition searchClauseDefinition = null;
		try {
			JAXBElement<?> jaxb = (JAXBElement<?>)
					unmarshaller.unmarshal(new ByteArrayInputStream(xcql.getBytes(StandardCharsets.UTF_8)));
			// choose a type cast based on XML root element
			if ("searchClause".equals(jaxb.getName().getLocalPart())) {
				triple.setSearchClause(((JAXBElement<SearchClauseDefinition>) jaxb).getValue());
				return triple;
			} else if ("triple".equals(jaxb.getName().getLocalPart())) {
				return ((JAXBElement<TripleDefinition>) jaxb).getValue();
			} else {
				LOG.errorf("failed to read xcql: %s", xcql);
			}
		} catch (JAXBException e) {
			LOG.errorf("failed to parse xcql from query: %s -- %s", e.getMessage(), node.toXCQL());
		} catch (NullPointerException e) {
			// jaxb may have been null when doing ((CAST) jaxb).getValue()
		} catch (ClassCastException e) {
			LOG.errorf("could not cast parsed to query to SearchClauseDefinition, query: %s", query);
		}
		return triple;
	}

	public static class CQLQuery implements Query<CQLNode> {

		private final String rawQuery;

		private final CQLNode parsedQuery;

		private final String version;

		private final TripleDefinition xcql;

		private CQLQuery(String rawQuery, CQLNode parsedQuery, String version, TripleDefinition xcql) {

			this.rawQuery = rawQuery;
			this.parsedQuery = parsedQuery;
			this.version = version;
			this.xcql = xcql;
		}

		@Override
		public String queryType() {
			return CQL_QUERY_TYPE;
		}

		@Override
		public String rawQuery() {
			return rawQuery;
		}

		@Override
		public String version() {
			return version;
		}

		@Override
		public CQLNode parsedQuery() {
			return parsedQuery;
		}

		@Override
		public EchoedSearchRetrieveRequestDefinition echo() {
			EchoedSearchRetrieveRequestDefinition echo = new EchoedSearchRetrieveRequestDefinition();
			echo.setQuery(rawQuery);
			echo.setQueryType(CQL_QUERY_TYPE);
			echo.setVersion(version);
			// XCQL from query
			XcqlDefinition parsed = new XcqlDefinition();
			parsed.setTriple(xcql);
			echo.getXQuery().add(parsed);
			return echo;
		}
	}
}
