package de.ulbms.scdh.search.fcs.adapter.solr;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.solr.SolrConfigMapping;
import de.ulbms.scdh.search.sru.model.diagnostic.DiagnosticComplexType;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Set;
import org.apache.solr.client.solrj.request.SolrQuery;
import org.jboss.logging.Logger;
import org.z3950.zing.cql.*;

/**
 * The {@link SolrBasicSearchAdapter} converts a CQL query to a Solr query.
 * This adapter supports a limited set of CQL known as Basic Search in Clarin FCS.
 */
@ApplicationScoped
public class SolrBasicSearchAdapter
		implements QueryBuilder<CQLQueryParser.CQLQuery, SolrQuery, SolrConfigMapping.Collection> {

	private static final Logger LOG = Logger.getLogger(SolrBasicSearchAdapter.class);

	public static final String SOLR_QUERY_TYPE = "solr";

	private final SRUDiagnosticContext diagnosticContext;
	private final Configuration surConfig;
	private final FcsHelper fcsHelper;

	public SolrBasicSearchAdapter(
			SRUDiagnosticContext diagnosticContext, Configuration surConfig, FcsHelper fcsHelper) {
		this.diagnosticContext = diagnosticContext;
		this.surConfig = surConfig;
		this.fcsHelper = fcsHelper;
	}

	@Override
	public String from() {
		return SRUConstants.SRU_QUERY_TYPE_CQL;
	}

	@Override
	public String to() {
		return SOLR_QUERY_TYPE;
	}

	@Override
	public Class<CQLQueryParser.CQLQuery> fromClass() {
		return CQLQueryParser.CQLQuery.class;
	}

	@Override
	public SolrQuery build(
			CQLQueryParser.CQLQuery sourceQuery,
			SolrConfigMapping.Collection config,
			int startRecord,
			int maximumRecords) {
		// Is the data view type also required?
		SolrQuery query = new SolrQuery();
		String converted;
		if (sourceQuery instanceof CQLQueryParser.CQLQuery cql) {
			converted = convertCQLtoSolrQuery(cql.parsedQuery(), config);
			// Solr is 0-indexed, but in SRU startRecord is 1-indexed
			query.set("start", startRecord - 1);
			query.set("rows", maximumRecords);
			if (!fcsHelper.hasFcsContext()) {
				query.set("q", converted);
			} else {
				query.set("q", pidFilter(config) + " AND " + converted);
			}
			// query.set("fl", config.fl());
			query.set("hl", String.valueOf(surConfig.searchRetrieve().highlighting()));
			query.set("hl.fl", config.hitsField().q());
			query.set("hl.simple.pre", surConfig.searchRetrieve().highlightingPre());
			query.set("hl.simple.post", surConfig.searchRetrieve().highlightingPost());
			query.set("hl.fragsize", surConfig.searchRetrieve().highlightingFragmentSize());
			if (cql.parsedQuery() instanceof CQLTermNode) {
				query.set("hl.q", converted);
			} else {
				query.set("hl.q", config.hitsField().q() + ":" + converted);
			}
			LOG.debugf("solr query: %s", query);
		} else {
			addDiagnostic(SRUConstants.SRU_QUERY_SYNTAX_ERROR, "the wrong parser!", config.resources());
			throw new RuntimeException("parser error");
		}
		return query;
	}

	/**
	 * adapted <code>de.saw_leipzig.textplus.webservices.fcs.lexfcs_solr_endpoint.query.CQLToSolrConverter</code>
	 * @see <a href="https://github.com/saw-leipzig/lexfcs-endpoint/blob/main/lexfcs-solr-endpoint/src/main/java/de/saw_leipzig/textplus/webservices/fcs/lexfcs_solr_endpoint/query/CQLToSolrConverter.java">sources on GitHub</a>
	 */
	private String convertCQLtoSolrQuery(final CQLNode node, SolrConfigMapping.Collection config) {
		// LOGGER.debug("Query dump:\n{}", node.toXCQL());
		StringBuilder sb = new StringBuilder();
		convertCQLtoSolrSingle(node, sb, config);
		return sb.toString();
	}

	/**
	 * adapted <code>de.saw_leipzig.textplus.webservices.fcs.lexfcs_solr_endpoint.query.CQLToSolrConverter</code>
	 * @see <a href="https://github.com/saw-leipzig/lexfcs-endpoint/blob/main/lexfcs-solr-endpoint/src/main/java/de/saw_leipzig/textplus/webservices/fcs/lexfcs_solr_endpoint/query/CQLToSolrConverter.java">sources on GitHub</a>
	 */
	private void convertCQLtoSolrSingle(final CQLNode node, StringBuilder sb, SolrConfigMapping.Collection config) {
		if (node instanceof CQLTermNode tn) {
			// final var tn = ((CQLTermNode) node);
			if (tn.getIndex() != null && !"cql.serverChoice".equalsIgnoreCase(tn.getIndex())) {
				addDiagnostic(
						SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
						"Queries with queryType 'cql' do not support index/relation on '"
								+ node.getClass().getSimpleName() + "' by this FCS Endpoint.",
						config.resources());
			}
			//// sb.append("{!parent which=\"_type:entry\"");
			//// sb.append(' ');
			//// sb.append("v=\"");
			//// sb.append("+_type:value_*");
			//// sb.append(' ');
			//// sb.append("+value_text:");
			//// sb.append("\\\""); // quotes for value_text:
			sb.append(config.hitsField().q());
			sb.append(":");

			String term = tn.getTerm();
			term = term.replace("\\", "\\\\"); // escape backslashes
			term = term.replace("\"", "\\\""); // escape quotes
			term = term.replace("\\", "\\\\"); // escape backslashes again for nested v="" expression
			// (I think, at least the quotes need to be escaped again!)
			sb.append(term);

			//// sb.append("\\\""); // quotes for value_text:
			//// sb.append("\""); // v=
			//// sb.append("}"); // parent block query
		} else if (node instanceof CQLBooleanNode bn) {
			if (!bn.getModifiers().isEmpty()) {
				addDiagnostic(
						SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
						"Queries with queryType 'cql' do not support modifiers on '"
								+ node.getClass().getSimpleName() + "' by this FCS endpoint.",
						config.resources());
			}
			sb.append("( ");
			convertCQLtoSolrSingle(bn.getLeftOperand(), sb, config);
			switch (node) {
				case CQLOrNode n -> sb.append(" OR ");
				case CQLAndNode n -> sb.append(" AND ");
				case CQLNotNode n -> sb.append(" NOT ");
				default ->
					addDiagnostic(
							SRUConstants.SRU_QUERY_FEATURE_UNSUPPORTED,
							"Queries with queryType 'cql' do not support boolean operator '"
									+ node.getClass().getSimpleName() + "' by this FCS endpoint",
							config.resources());
			}
			convertCQLtoSolrSingle(bn.getRightOperand(), sb, config);
			sb.append(" )");
		} else {
			addDiagnostic(
					SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
					"Queries with queryType 'cql' do not support '"
							+ node.getClass().getSimpleName() + "' by this FCS Endpoint.",
					config.resources());
		}
	}

	private String pidFilter(SolrConfigMapping.Collection config) {
		StringBuilder sb = new StringBuilder();
		List<String> pids = fcsHelper.getFcsContext();
		if (fcsHelper.getFcsContext().size() > 1) {
			sb.append("( ");
			boolean first = true;
			for (var pid : pids) {
				if (first) {
					first = false;
				} else {
					sb.append(" OR ");
				}
				sb.append(config.hitsFields().pidAndAncestors());
				sb.append(":");
				sb.append(pid);
			}
			sb.append(" )");
		} else {
			sb.append(config.hitsFields().pidAndAncestors());
			sb.append(":");
			sb.append(pids.getFirst());
		}
		return sb.toString();
	}

	private void addDiagnostic(String code, String message, Set<String> details) {
		Log.errorf("CQL query paser error: %s %s", code, message);
		details.forEach(resourceId -> {
			DiagnosticComplexType diags = new DiagnosticComplexType();
			diags.setUri(code);
			diags.setDetails(resourceId);
			diags.setMessage(message);
			diagnosticContext.add(diags);
		});
	}
}
