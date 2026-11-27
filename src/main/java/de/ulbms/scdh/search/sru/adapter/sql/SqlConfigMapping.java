package de.ulbms.scdh.search.sru.adapter.sql;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.util.Map;
import java.util.Optional;

@ConfigMapping(prefix = "sql")
public interface SqlConfigMapping {

	Map<String, Backend> backends();

	interface Backend {

		SearchSpec basicSearch();

		/**
		 * A specification of column names for the Hits dataview
		 */
		HitsSpec hitsSpec();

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
	}

	/**
	 * Names of columns for the Hits dataview.
	 */
	interface HitsSpec {

		@WithDefault("pid")
		String pid();

		@WithDefault("ref")
		String ref();

		@WithDefault("text")
		String text();
	}
}
