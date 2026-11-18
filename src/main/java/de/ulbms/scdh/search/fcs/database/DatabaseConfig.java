package de.ulbms.scdh.search.fcs.database;

import io.smallrye.config.ConfigMapping;
import java.util.Map;
import java.util.Set;

@ConfigMapping(prefix = "")
public interface DatabaseConfig {

	Map<String, Database> databases();

	interface Database {

		Set<String> resources();

		String type();
	}
}
