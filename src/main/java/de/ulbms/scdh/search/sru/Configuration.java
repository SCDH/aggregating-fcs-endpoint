package de.ulbms.scdh.search.sru;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.util.Map;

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

	Explain explain();

	SearchRetrieve searchRetrieve();

	@ConfigMapping(prefix = "sru")
	interface SRU {

		String version();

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

		@WithDefault("")
		String database();
	}

	@ConfigMapping(prefix = "xml")
	interface Xml {

		@WithDefault("true")
		boolean indent();
	}

	@ConfigMapping(prefix = "explain")
	interface Explain {

		@ConfigMapping(prefix = "explain.index-info")
		interface IndexInfo {

			@ConfigMapping(prefix = "explain.index-info.set")
			interface Set {

				String identifier();

				String name();

				Map<String, Map<String, String>> title();
			}
		}

		@ConfigMapping(prefix = "explain.database-info")
		interface DatabaseInfo {

			Map<String, Map<String, String>> title();

			Map<String, Map<String, String>> description();

			Map<String, Map<String, String>> author();
		}
	}

	@ConfigMapping(prefix = "search-retrieve")
	interface SearchRetrieve {

		@WithDefault("true")
		boolean highlighting();

		@WithDefault("<hits:Hit>")
		String highlightingPre();

		@WithDefault("</hits:Hit>")
		String highlightingPost();

		@WithDefault("10")
		Integer highlightingFragmentSize();
	}
}
