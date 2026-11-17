package de.ulbms.scdh.search.fcs.database.solr;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "solr")
public interface SolrConfigMapping {

	@WithDefault("http://localhost:8983/solr")
	String baseUrl();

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

		@WithDefault("fcs-pid")
		String pidField();

		@WithDefault("fcs-landing-page-uri")
		String landingPageUriField();

	}
}
