package de.ulbms.scdh.search.sru.adapter.solr;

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
	}

	interface SolrConfig {

		@WithDefault("http://localhost:8983/solr")
		String baseUrl();

		Set<Collection> collections();

		@WithDefault("fcs")
		String collection();
	}

	interface Query {

		@WithDefault("_type:Resource")
		String q();

		@WithDefault("*,[child childFilter=_type:ResourceProperty]")
		String fl();
	}

	interface HitsField {

		@WithDefault("fcs-dataview-hits")
		String q();
	}

	interface EndpointDescription {

		// @WithDefault("q=_type:Resource&fl=*,[child childFilter=_type:ResourceProperty]")
		Query query();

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

		/**
		 * This field is queried when <code>x-fcs-context</code> selects a (set of) resource to search in. In
		 * the Solr schema, it should be a multi value field of type string.
		 */
		@WithDefault("fcs-pid-and-ancestors")
		String pidAndAncestors();

		@WithDefault("fcs-landing-page-uri")
		String landingPageUri();

		@WithDefault("fcs-languages")
		String languages();

		@WithDefault("fcs-dataview-hits")
		String content();
	}

	interface Collection {

		@WithDefault("fcs")
		String name();

		@WithDefault("2000")
		Integer timeout();

		Query query();

		/**
		 * Used in CQL Query Adapter to determine, which field to search on
		 * TODO: naming! And: Should this be decoupled from the thing below or coupled?
		 */
		HitsField hitsField();

		/**
		 * Used in hits dataview to determine, from which field to retrieve from
		 */
		Fields hitsFields();

		Set<String> resources();

		/**
		 * Whether the collection dynamically provides resources for the endpoint description
		 */
		@WithDefault("false")
		boolean dynamicResources();

		EndpointDescription endpointDescription();

		Fields endpointDescriptionFields();
	}
}
