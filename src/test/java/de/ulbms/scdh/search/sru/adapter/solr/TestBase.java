package de.ulbms.scdh.search.sru.adapter.solr;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import java.util.Map;

public class TestBase extends de.ulbms.scdh.search.sru.TestBase {

	protected SolrConfigMapping.Collection createTestCollectionConfig(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(SolrConfigMapping.Collection.class, "test.collection")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(SolrConfigMapping.Collection.class, "test.collection");
	}
}
