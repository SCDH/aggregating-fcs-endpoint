package de.ulbms.scdh.search.fcs.database.sql;

import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import eu.clarin.sru.server.fcs.Constants;
import io.vertx.mutiny.sqlclient.Row;
import io.vertx.mutiny.sqlclient.RowSet;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/**
 * The {@link SqlHits} bean is a <code>application/x-clarin-fcs-hits+xml</code> {@link DataView} for
 * Solr query responses.
 * */
@ApplicationScoped
public class SqlHits implements DataView<RowSet<Row>, SqlConfigMapping.Backend> {
	@Override
	public String identifier() {
		return Constants.NS_HITS;
	}

	@Override
	public Class<RowSet<Row>> forInput() {
		return null; // TODO
	}

	@Override
	public SearchBatch toBatch(RowSet<Row> item, SqlConfigMapping.Backend configuration) {
		// TODO
		return null;
	}

	@Override
	public List<RecordDefinition> toXml(RowSet<Row> item, SqlConfigMapping.Backend configuration) {
		// TODO
		return List.of();
	}
}
