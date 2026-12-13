package de.ulbms.scdh.search.sru.adapter.sql;

import io.quarkus.arc.properties.IfBuildProperty;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.util.Map;
import java.util.Optional;

@ConfigMapping(prefix = "sql")
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public interface SqlConfigMapping {

	Map<String, Backend> backends();

	interface Backend {

		@WithDefault("2000")
		Integer timeout();

		/**
		 * The {@link SearchSpec} for the FCS basic search.
		 */
		SearchSpec basicSearch();

		/**
		 * A specification of column names for the Hits dataview
		 */
		ResultSpec hitsSpec();

		/**
		 * The {@link SearchSpec} for querying for <code>fcs:Record</code> elements for the endpoint description.
		 */
		SearchSpec recordSearch();

		/**
		 * The {@link ResultSpec} for querying for <code>fcs:Record</code> elements for the endpoint description.
		 */
		ResultSpec recordSpec();

		@WithDefault("true")
		boolean hasNestedRecords();

		/**
		 * Max length of result text in characters.
		 */
		@WithDefault("250")
		int resultMaxLength();

		/**
		 * The wildcard character in a prepared SQL query. This depends on the backend. <code>?</code> in mysql and
		 * <code>$1</code> and <code>$2</code> etc. in PostgreSQL.
		 */
		@WithDefault("?")
		String wildcard();

		@WithDefault("1")
		int wildcardStart();

		@WithDefault("false")
		boolean wildcardsNumbered();
	}

	interface SearchSpec {

		/**
		 * CTE in front of SELECT
		 */
		Optional<String> cte();

		/**
		 * table name or JOIN
		 */
		String table();

		/**
		 * vector of columns SELECTed, optionally with AS aliases
		 */
		String select();

		/**
		 * column name in WHERE clause
		 */
		String column();

		/**
		 * static part of the WHERE clause, added with <code> AND ...</code>
		 */
		Optional<String> where();

		/**
		 * column name in addendum for constraining search to certain resources with ' WHERE pid IN (x-fcs-context) '
		 */
		@WithDefault("pid")
		String pidColum();
	}

	/**
	 * Names of columns for the Hits dataview.
	 */
	interface ResultSpec {

		@WithDefault("pid")
		String pid();

		@WithDefault("ref")
		String ref();

		@WithDefault("text")
		String text();

		/**
		 * Used in the endpoint description for nested resources: PID of parent resource
		 */
		@WithDefault("parent")
		String parent();

		@WithDefault("id")
		String parentForeign();

		/**
		 * The column type of the <code>parent</code> and <code>parentForeign</code> columns
		 */
		@WithDefault("int")
		String parentType();

		public static Class<?> toClass(String clazz) {
			return switch (clazz) {
				case "int" -> Integer.class;
				case "text" -> String.class;
				default -> null;
			};
		}

		@WithDefault("title")
		String title();

		@WithDefault("false")
		Boolean titleIsArray();

		@WithDefault("title_language")
		String titleLang();

		@WithDefault("institution")
		String institution();

		@WithDefault("false")
		Boolean institutionIsArray();

		@WithDefault("institution_language")
		String institutionLang();

		@WithDefault("description")
		String description();

		@WithDefault("false")
		Boolean descriptionIsArray();

		@WithDefault("description_language")
		String descriptionLang();

		@WithDefault("languages")
		String languages();

		@WithDefault("true")
		Boolean languagesIsArray();

		/**
		 * Does not specify a column, but fallback language in case of missing language data.
		 */
		@WithDefault("eng")
		String defaultLanguage();
	}
}
