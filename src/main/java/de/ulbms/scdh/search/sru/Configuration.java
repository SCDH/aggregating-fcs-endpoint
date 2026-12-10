package de.ulbms.scdh.search.sru;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * These interfaces define configuration properties related to the SRU endpoint.
 * They use {@link ConfigMapping} for mapping application properties to programmatically accessible values.</p>
 *
 * See <code>aplication.properties</code> file in this app.
 *
 * @see <a href="https://quarkus.io/guides/config-reference/#configmapping">Quarkus Documentation</a>
 * @see <a href="https://smallrye.io/smallrye-config/Main/config/mappings/">SmallRye Config Mappings</a>
 */
@ConfigMapping
public interface Configuration {

	SRU sru();

	Server server();

	Xml xml();

	SearchRetrieveFragmentFormat searchRetrieve();

	@ConfigMapping(prefix = "sru")
	interface SRU {

		@WithDefault("2.0")
		String version();

		@WithDefault("http://explain.z3950.org/dtd/2.0/")
		String recordSchema();
	}

	@ConfigMapping(prefix = "server")
	interface Server {

		@WithDefault("http://localhost")
		String host();

		@WithDefault("8080")
		int port();

		@WithDefault("443")
		int sslPort();

		@WithDefault("Solr")
		String database();
	}

	@ConfigMapping(prefix = "xml")
	interface Xml {

		@WithDefault("true")
		boolean indent();
	}

	@ConfigMapping(prefix = "search-retrieve")
	interface SearchRetrieveFragmentFormat {

		@WithDefault("true")
		boolean highlighting();

		@WithDefault("<hits:Hit>")
		String highlightingPre();

		@WithDefault("</hits:Hit>")
		String highlightingPost();

		/**
		 * Count of words before first highlighted term.<p/>
		 *
		 * Used by the {@link de.ulbms.scdh.search.sru.adapter.Highlighter}.
		 */
		@WithDefault("5")
		int wordsBeforeMatch();

		/**
		 * Count of words after first highlighted term.<p/>
		 *
		 * Used by the {@link de.ulbms.scdh.search.sru.adapter.Highlighter}.
		 */
		@WithDefault("5")
		int wordsAfterMatch();

		@WithDefault("10")
		Integer highlightingFragmentSize();

		/**
		 * Max length in characters. Used as fallback when tokenization fails.
		 */
		@WithDefault("100")
		int maxCharacters();
	}
}
