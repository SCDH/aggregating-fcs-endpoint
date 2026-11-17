package de.ulbms.scdh.search.sru.config;

import io.smallrye.config.ConfigMapping;
import java.util.Map;

/**
 * The {@link Explain} interface defines configuration properties related to the <code>zr:explain</code> element.
 * It uses {@link ConfigMapping} for mapping application properties to programmatically accessible values.</p>
 *
 * See <code>aplication.properties</code> file in this app.
 *
 * @see <a href="https://quarkus.io/guides/config-reference/#configmapping">Quarkus Documentation</a>
 * @see <a href="https://smallrye.io/smallrye-config/Main/config/mappings/">SmallRye Config Mappings</a>
 */
@ConfigMapping(prefix = "explain")
public interface Explain {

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
