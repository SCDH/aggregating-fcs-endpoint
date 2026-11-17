package de.ulbms.scdh.search.sru;

import io.smallrye.config.ConfigMapping;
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
public interface Configuration {

	@ConfigMapping(prefix = "sru")
	interface SRU {

		String version();

		String recordSchema();
	}

	@ConfigMapping(prefix = "server")
	interface Server {

		String host();

		int port();

		int sslPort();

		String database();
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
}
