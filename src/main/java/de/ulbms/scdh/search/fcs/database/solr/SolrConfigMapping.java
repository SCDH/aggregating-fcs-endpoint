package de.ulbms.scdh.search.fcs.database.solr;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.util.Map;
import java.util.Set;

@ConfigMapping(prefix = "")
public interface SolrConfigMapping {

	Map<String, Database> databases();

	interface Database {

		Set<String> resources();

		String type();

		SolrConfig solr();

		interface SolrConfig {

			@WithDefault("http://localhost:8983/solr")
			String baseUrl();

			Set<Collection> collections();

			interface Collection {

				@WithDefault("fcs")
				String name();

				@WithDefault("?q={{query}}&fl=*,[child childFilter=_type:ResourceProperty]")
				String queryTemplate();

				Set<String> resources();
			}

			@WithDefault("fcs")
			String collection();

			@ConfigMapping(prefix = "solr.endpoint-description")
			interface EndpointDescription {

				@WithDefault("_type:Resource")
				String q();

				@WithDefault("*,[child childFilter=_type:ResourceProperty]")
				String fl();

				@WithDefault("10")
				long timeout();

				@WithDefault("ResourceProperty")
				String resourcePropertyType();

				@WithDefault("title")
				String titleKey();

				@WithDefault("description")
				String descriptionKey();

				@WithDefault("author")
				String authorKey();
			}

			@ConfigMapping(prefix = "solr.fields")
			interface Fields {

				@WithDefault("_type")
				String type();

				@WithDefault("_key")
				String key();

				@WithDefault("_value")
				String value();

				@WithDefault("_lang")
				String lang();

				@WithDefault("fcs-pid")
				String pidField();

				@WithDefault("fcs-landing-page-uri")
				String landingPageUri();

				@WithDefault("fcs-languages")
				String languages();
			}
		}
	}
}
