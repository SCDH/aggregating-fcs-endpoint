package de.ulbms.scdh.search.sru.adapter.sql;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import java.util.Map;

public class TestBase extends de.ulbms.scdh.search.sru.TestBase {

	protected SqlConfigMapping.Backend createTestBackends(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(SqlConfigMapping.Backend.class, "test.sql-backend")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(SqlConfigMapping.Backend.class, "test.sql-backend");
	}
}
