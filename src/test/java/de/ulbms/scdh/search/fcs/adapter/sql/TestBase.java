package de.ulbms.scdh.search.fcs.adapter.sql;

import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import java.util.Map;

public class TestBase extends de.ulbms.scdh.search.sru.TestBase {

	protected Map<String, String> TEST_CONFIG = Map.of(
			"sql.backends.basic-search.column",
			"u",
			"sql.backends.basic-search.select",
			"u, id",
			"sql.backends.basic-search.table",
			" yet ",
			"sql.backends.record-search.column",
			"*",
			"sql.backends.record-search.select",
			"*",
			"sql.backends.record-search.table",
			"resources");

	protected SqlConfigMapping.Backend createTestBackends(Map<String, String> overrides) {
		SmallRyeConfig config = new SmallRyeConfigBuilder()
				.withMapping(SqlConfigMapping.Backend.class, "sql.backends")
				.withSources(new PropertiesConfigSource(overrides, "test-source"))
				.build();
		return config.getConfigMapping(SqlConfigMapping.Backend.class, "sql.backends");
	}
}
