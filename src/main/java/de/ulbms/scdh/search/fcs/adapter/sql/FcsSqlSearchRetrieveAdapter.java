package de.ulbms.scdh.search.fcs.adapter.sql;

import de.ulbms.scdh.search.fcs.FcsHelper;
import de.ulbms.scdh.search.sru.adapter.sql.*;
import io.quarkus.arc.properties.IfBuildProperty;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

@ApplicationScoped
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public class FcsSqlSearchRetrieveAdapter extends SqlSearchRetrieveAdapter {

	@Inject
	FcsHelper fcsUtils;

	@Override
	protected Uni<List<SqlBackendRegistry.SqlTarget>> filterBackends() {
		if (!fcsUtils.hasFcsContext()) {
			return super.filterBackends();
		}
		return Uni.combine()
				.all()
				.unis(fcsUtils.getBackendsRequiredForContext(), super.filterBackends())
				.asTuple()
				// tuple: (set of required backends, list of sql-backends)
				.map(tuple -> tuple.getItem2().stream()
						.filter(backend -> tuple.getItem1().contains(backend.name()))
						.toList());
	}
}
