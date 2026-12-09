package de.ulbms.scdh.search.sru.query;

import de.ulbms.scdh.search.sru.model.response.EchoedSearchRetrieveRequestDefinition;
import de.ulbms.scdh.search.sru.model.xcql.SearchClauseDefinition;
import de.ulbms.scdh.search.sru.model.xcql.TripleDefinition;
import de.ulbms.scdh.search.sru.model.xcql.XcqlDefinition;
import de.ulbms.scdh.search.sru.operations.SearchRetrieve;
import eu.clarin.sru.server.fcs.Constants;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.jboss.logging.Logger;
import org.z3950.zing.cql.*;

/**
 * A {@link QueryParser} implementation for CQL queries. It is based on the {@link CQLParser}.
 */
@Singleton
public class CQLQueryParser implements QueryParser<CQLNode> {

	private static final Logger LOG = Logger.getLogger(CQLQueryParser.class);

	public static final String CQL_QUERY_TYPE = "cql";

	private final SearchRetrieve handler;
	private final Unmarshaller unmarshaller;

	@Inject
	public CQLQueryParser(SearchRetrieve handler, Unmarshaller unmarshaller) {
		this.handler = handler;
		this.unmarshaller = unmarshaller;
	}

	@Override
	public String getQueryType() {
		return CQL_QUERY_TYPE;
	}

	@Override
	public URI getCapability() {
		return Constants.CAP_BASIC_SEARCH;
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
			List<String> terms = new ArrayList<>();
			getTerms(parsed, terms);
			return new CQLQuery(handler, query, parsed, version, parseXcql(parsed), terms);
		} catch (CQLParseException e) {
			LOG.errorf("bad cql query: %s", e.getMessage());
			throw new ParserException(e.getMessage());
		} catch (IOException e) {
			LOG.errorf("failed to parse cql query: %s", e.getMessage());
			throw new ParserException(e.getMessage());
		}
	}

	/**
	 * A {@link CQLNode} from zing provides a XCQL representation. This method uses it for JAXB elements from it.
	 * @param node - the CQL node
	 * @return a {@link TripleDefinition} object representing the query
	 */
	protected TripleDefinition parseXcql(CQLNode node) {
		TripleDefinition triple = new TripleDefinition(); // used as default return object
		// XML from zing is missing namespaces, so they have to be added
		String xcql = node.toXCQL();
		LOG.debugf("unmarshalling xcql query: %s", xcql);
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
		} catch (JAXBException | NullPointerException | ClassCastException e) {
			LOG.errorf("failed to parse xcql from query: %s -- %s", e.getMessage(), node.toXCQL());
		}
		return triple;
	}

	/**
	 * Walks the query given in node and adds terms to the terms list.
	 */
	protected void getTerms(CQLNode node, List<String> terms) {
		if (node instanceof CQLTermNode term) {
			terms.add(term.getTerm());
		} else if (node instanceof CQLBooleanNode booleanNode) {
			getTerms(booleanNode.getLeftOperand(), terms);
			getTerms(booleanNode.getRightOperand(), terms);
		}
	}

	public static class CQLQuery implements Query<CQLNode> {

		private final SearchRetrieve handler;

		private final String rawQuery;

		private final CQLNode parsedQuery;

		private final String version;

		private final TripleDefinition xcql;

		private final List<String> terms;

		private CQLQuery(
				SearchRetrieve handler,
				String rawQuery,
				CQLNode parsedQuery,
				String version,
				TripleDefinition xcql,
				List<String> terms) {
			this.handler = handler;
			this.rawQuery = rawQuery;
			this.parsedQuery = parsedQuery;
			this.version = version;
			this.xcql = xcql;
			this.terms = terms;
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
		public List<String> terms() {
			return this.terms;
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

		@Override
		public SearchRetrieve getHandler() {
			return handler;
		}
	}
}
