package de.ulbms.scdh.search.sru.adapter.sql;

import io.quarkus.arc.InjectableInstance;
import io.quarkus.arc.InstanceHandle;
import io.quarkus.reactive.datasource.ReactiveDataSource;
import io.quarkus.runtime.Startup;
import io.vertx.mutiny.sqlclient.Pool;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;
import java.lang.annotation.Annotation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jboss.logging.Logger;

/**
 * The {@link SqlBackendRegistry} manages connection pools to all the configured SQL backends.
 */
@Startup
@ApplicationScoped
public class SqlBackendRegistry {

	private static final Logger LOG = Logger.getLogger(SqlBackendRegistry.class);

	public record SqlTarget<P extends Pool>(String name, P pool, SqlConfigMapping.Backend config) {}

	final Map<String, SqlTarget<? extends Pool>> targetsByName = new HashMap<>();

	@Inject
	public SqlBackendRegistry(@Any InjectableInstance<? extends Pool> pools, SqlConfigMapping config) {
		for (InstanceHandle<? extends Pool> handle : pools.handles()) {
			if (!handle.getBean().isActive()) {
				continue;
			}
			resolveDatasourceName(handle).ifPresent(name -> {
				SqlConfigMapping.Backend target = config.backends().get(name);
				targetsByName.put(name, new SqlTarget<>(name, handle.get(), target));
				LOG.infof("SQL connector '%s': %s", name, handle.get());
			});
		}
	}

	private Optional<String> resolveDatasourceName(InstanceHandle<? extends Pool> handle) {
		if (handle.getBean() == null) {
			return Optional.empty();
		}
		for (Annotation qualifier : handle.getBean().getQualifiers()) {
			if (qualifier instanceof ReactiveDataSource named) {
				return Optional.of(named.value());
			}
		}
		return Optional.of("default");
	}

	public SqlTarget<? extends Pool> getTargetByName(String name) {
		if (targetsByName.containsKey(name)) {
			return targetsByName.get(name);
		}
		return null;
	}

	public List<SqlTarget<? extends Pool>> all() {
		return List.copyOf(targetsByName.values());
	}
}
