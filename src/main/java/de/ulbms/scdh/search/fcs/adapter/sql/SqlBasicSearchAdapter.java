package de.ulbms.scdh.search.fcs.adapter.sql;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.adapter.sql.SqlQuerySpec;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.arc.properties.IfBuildProperty;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.regex.Pattern;
import org.z3950.zing.cql.*;

/**
 * The {@link SqlBasicSearchAdapter} is a {@link QueryBuilder} translating CQL to SQL. This adapter supports a limited set CQL
 * known as Basic Search in Clarin FCS.
 */
@ApplicationScoped
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public class SqlBasicSearchAdapter
		implements QueryBuilder<CQLQueryParser.CQLQuery, SqlQuerySpec, SqlConfigMapping.Backend> {

	public static final String SQL_QUERY_TYPE = "sql";

	private static final Pattern SQL_IDENTIFIER = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");
	private static final Pattern BOOLEAN_TOKEN_STRIP = Pattern.compile("[+\\-><()~*@\"\\s]+");

	private final SRUDiagnosticContext diagnosticContext;
	private final FcsHelper fcsHelper;

	@Inject
	public SqlBasicSearchAdapter(SRUDiagnosticContext diagnosticContext, FcsHelper fcsHelper) {
		this.diagnosticContext = diagnosticContext;
		this.fcsHelper = fcsHelper;
	}

	@Override
	public String from() {
		return SRUConstants.SRU_QUERY_TYPE_CQL;
	}

	@Override
	public String to() {
		return SQL_QUERY_TYPE;
	}

	@Override
	public Class<CQLQueryParser.CQLQuery> fromClass() {
		return CQLQueryParser.CQLQuery.class;
	}

	@Override
	public SqlQuerySpec build(
			CQLQueryParser.CQLQuery cqlQuery,
			SqlConfigMapping.Backend configuration,
			int startRecord,
			int maximumRecords) {
		SqlQueryWriter sb = SqlQueryWriter.fromConfig(configuration);
		renderNode(cqlQuery.parsedQuery(), configuration, sb);
		if (fcsHelper.hasFcsContext()) {
			// append to WHERE clause: AND pid in ('resource1', 'resource2', 'resource3')
			sb.append(" AND " + configuration.basicSearch().pidColum() + " IN (");
			boolean first = true;
			for (var pid : fcsHelper.getFcsContext()) {
				if (!first) {
					sb.append(",");
				} else {
					first = false;
				}
				sb.append(" '" + escapeLike(pid) + "' ");
			}
			sb.append(")");
		}
		return new SqlQuerySpec(sb.out(), sb.nextWildcardNumber());
	}

	private void renderNode(CQLNode node, SqlConfigMapping.Backend config, SqlQueryWriter sb) {
		switch (node) {
			case null -> sb.append("1 = 1");
			case CQLBooleanNode boolNode -> {
				if (!boolNode.getModifiers().isEmpty()) {
					diagnosticContext.add(
							SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
							"Queries with queryType 'cql' do not support modifiers on '"
									+ node.getClass().getSimpleName() + "' by this FCS endpoint.");
				}
				sb.append("(");
				renderNode(boolNode.getLeftOperand(), config, sb);
				switch (boolNode) {
					case CQLAndNode ignored -> sb.append(" AND ");
					case CQLOrNode ignored -> sb.append(" OR ");
					case CQLNotNode ignored -> sb.append(" NOT ");
					default -> {
						diagnosticContext.add(
								SRUConstants.SRU_QUERY_FEATURE_UNSUPPORTED,
								"Queries with queryType 'cql' do not support boolean operator '"
										+ node.getClass().getSimpleName() + "' by this FCS endpoint");
						throw new IllegalArgumentException();
					}
				}
				renderNode(boolNode.getRightOperand(), config, sb);
				sb.append(")");
			}
			case CQLTermNode termNode -> renderTerm(termNode, config, sb);
			default ->
				throw new IllegalArgumentException(
						"Unsupported CQL AST node: " + node.getClass().getName());
		}
	}

	protected void renderTerm(CQLTermNode termNode, SqlConfigMapping.Backend config, SqlQueryWriter sb) {
		if (termNode.getIndex() != null && !"cql.serverChoice".equalsIgnoreCase(termNode.getIndex())) {
			diagnosticContext.add(
					SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
					"Queries with queryType 'cql' do not support index/relation on '"
							+ termNode.getClass().getSimpleName() + "' by this FCS Endpoint.");
		}
		sb.append(config.basicSearch().column() + " LIKE ");
		// params.add("'%" + escapeLike(termNode.getTerm()) + "%'");
		// sb.addWildcard();
		sb.append("'%" + escapeLike(termNode.getTerm()) + "%'");
		sb.append(" ESCAPE '\\\\'");
	}

	private String escapeLike(String input) {
		return input.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	/**
	 * A PoJo helping for getting wildcards right for different backend types.
	 */
	protected static class SqlQueryWriter {

		private final StringBuilder sb = new StringBuilder();
		private final String wildcard;
		private final boolean isNumbered;
		private int wildcardNumber;

		public SqlQueryWriter(String wildcard, boolean isNumbered, int start) {
			this.wildcard = wildcard;
			this.isNumbered = isNumbered;
			this.wildcardNumber = start;
		}

		public static SqlQueryWriter fromConfig(SqlConfigMapping.Backend config) {
			return new SqlQueryWriter(config.wildcard(), config.wildcardsNumbered(), config.wildcardStart());
		}

		public void append(String s) {
			sb.append(s);
		}

		public void addWildcard() {
			sb.append(wildcard);
			if (isNumbered) sb.append(wildcardNumber);
			wildcardNumber++;
		}

		public String out() {
			return sb.toString();
		}

		public int nextWildcardNumber() {
			return wildcardNumber;
		}
	}
}
