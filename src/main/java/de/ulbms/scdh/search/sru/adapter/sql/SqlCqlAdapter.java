package de.ulbms.scdh.search.sru.adapter.sql;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.QueryBuilder;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import eu.clarin.sru.server.SRUConstants;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.z3950.zing.cql.*;

/**
 * The {@link SqlCqlAdapter} is a {@link QueryBuilder} translating CQL to SQL.
 */
@ApplicationScoped
public class SqlCqlAdapter implements QueryBuilder<CQLQueryParser.CQLQuery, SqlQuerySpec, SqlConfigMapping.Backend> {

	public static final String SQL_QUERY_TYPE = "sql";

	private static final Pattern SQL_IDENTIFIER = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");
	private static final Pattern BOOLEAN_TOKEN_STRIP = Pattern.compile("[+\\-><()~*@\"\\s]+");

	private final SRUDiagnosticContext diagnosticContext;

	@Inject
	public SqlCqlAdapter(SRUDiagnosticContext diagnosticContext) {
		this.diagnosticContext = diagnosticContext;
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
	public SqlQuerySpec build(CQLQueryParser.CQLQuery cqlQuery, SqlConfigMapping.Backend configuration) {
		List<Object> params = new ArrayList<>();
		SqlQueryWriter sb = SqlQueryWriter.fromConfig(configuration);
		renderNode(cqlQuery.parsedQuery(), configuration, params, sb);
		return new SqlQuerySpec(sb.out(), params, sb.nextWildcardNumber());
	}

	private void renderNode(CQLNode node, SqlConfigMapping.Backend config, List<Object> params, SqlQueryWriter sb) {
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
				renderNode(boolNode.getLeftOperand(), config, params, sb);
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
				renderNode(boolNode.getRightOperand(), config, params, sb);
				sb.append(")");
			}
			case CQLTermNode termNode -> renderTerm(termNode, config, params, sb);
			default ->
				throw new IllegalArgumentException(
						"Unsupported CQL AST node: " + node.getClass().getName());
		}
	}

	protected void renderTerm(
			CQLTermNode termNode, SqlConfigMapping.Backend config, List<Object> params, SqlQueryWriter sb) {
		if (termNode.getIndex() != null && !"cql.serverChoice".equalsIgnoreCase(termNode.getIndex())) {
			diagnosticContext.add(
					SRUConstants.SRU_CANNOT_PROCESS_QUERY_REASON_UNKNOWN,
					"Queries with queryType 'cql' do not support index/relation on '"
							+ termNode.getClass().getSimpleName() + "' by this FCS Endpoint.");
		}
		params.add("'%" + escapeLike(termNode.getTerm()) + "%'");
		sb.append(config.basicSearch().column() + " LIKE ");
		sb.addWildcard();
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
