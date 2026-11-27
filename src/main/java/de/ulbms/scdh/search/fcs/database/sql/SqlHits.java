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
import org.jboss.logging.Logger;

/**
 * The {@link SqlHits} bean is a <code>application/x-clarin-fcs-hits+xml</code> {@link DataView} for
 * Solr query responses.
 * */
@ApplicationScoped
public class SqlHits implements DataView<RowSet<Row>, SqlConfigMapping.Backend> {

	private static final Logger LOG = Logger.getLogger(SqlHits.class);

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
	public List<RecordDefinition> toXml(RowSet<Row> rows, SqlConfigMapping.Backend configuration) {
		LOG.debugf("transforming %s rows from SQL", rows.size());
		for (var row : rows) {
			LOG.debugf("row: %s", row.deepToString());
		}
		return List.of();
	}
}
