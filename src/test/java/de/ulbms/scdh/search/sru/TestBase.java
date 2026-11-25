package de.ulbms.scdh.search.sru;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import java.util.Map;

public class TestBase {

	public static final Map<String, String> BASIC_CONFIG_PROPERTIES = Map.of(
			"search-retrieve.server.database",
			"labase",
			"search-retrieve.sru.record-schema",
			"http://explain.z3950.org/dtd/2.0/",
			"search-retrieve.sru.version",
			"2.0");

	protected Configuration createTestSruConfig(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(Configuration.class, "search-retrieve")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(Configuration.class, "search-retrieve");
	}
}
