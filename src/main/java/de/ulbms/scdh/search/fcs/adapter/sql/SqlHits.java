package de.ulbms.scdh.search.fcs.adapter.sql;

import de.ulbms.scdh.search.fcs.model.hits.Result;
import de.ulbms.scdh.search.fcs.model.resource.DataViewType;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import de.ulbms.scdh.search.sru.model.response.StringOrXmlFragmentDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.fcs.Constants;
import io.quarkus.arc.properties.IfBuildProperty;
import io.vertx.mutiny.sqlclient.Row;
import io.vertx.mutiny.sqlclient.RowSet;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import org.jboss.logging.Logger;

/**
 * The {@link SqlHits} bean is a <code>application/x-clarin-fcs-hits+xml</code> {@link DataView} for
 * Solr query responses.
 * */
@ApplicationScoped
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public class SqlHits implements DataView<RowSet<Row>, SqlConfigMapping.Backend> {

	private static final Logger LOG = Logger.getLogger(SqlHits.class);

	de.ulbms.scdh.search.fcs.model.resource.ObjectFactory fcsResourceFactory =
			new de.ulbms.scdh.search.fcs.model.resource.ObjectFactory();

	@Override
	public String uri() {
		return Constants.NS_HITS;
	}

	@Override
	public String identifier() {
		return Constants.XML_PREFIX_HITS;
	}

	@Override
	public String type() {
		return Constants.MIMETYPE_HITS;
	}

	@Override
	public Class<RowSet<Row>> forInput() {
		return null; // TODO
	}

	@Override
	public SearchBatch toBatch(RowSet<Row> item, SqlConfigMapping.Backend configuration, Query<?> query) {
		// TODO
		return null;
	}

	@Override
	public List<RecordDefinition> toXml(RowSet<Row> rows, SqlConfigMapping.Backend configuration, Query<?> query) {
		LOG.debugf("transforming %s rows from SQL", rows.size());
		SqlConfigMapping.ResultSpec hitsSpec = configuration.hitsSpec();
		List<RecordDefinition> records = new ArrayList<>();
		for (var row : rows) {
			LOG.debugf("row: %s", row.deepToString());
			RecordDefinition record = new RecordDefinition();
			records.add(record);
			record.setRecordSchema(Constants.CLARIN_FCS_RECORD_SCHEMA);
			record.setRecordXMLEscaping(RecordXMLEscapingDefinition.XML);
			String pid = row.getString(hitsSpec.pid());
			ResourceType resource = new ResourceType();
			resource.setPid(pid);
			resource.setRef(row.getString(hitsSpec.ref()));
			ResourceType.ResourceFragment fragment = new ResourceType.ResourceFragment();
			resource.getResourceFragment().add(fragment);

			DataViewType dataView = new DataViewType();
			fragment.getDataView().add(dataView);
			dataView.setType(Constants.MIMETYPE_HITS);
			Result result = new Result();
			result.getContent().add(refine(row.getString(hitsSpec.text()), configuration));
			dataView.setAny(result);

			StringOrXmlFragmentDefinition r = new StringOrXmlFragmentDefinition();
			r.getContent().add(fcsResourceFactory.createResource(resource));
			record.setRecordData(r);
		}
		return records;
	}

	// basic refinement of matched text
	private String refine(String text, SqlConfigMapping.Backend configuration) {
		return text.substring(0, Math.min(configuration.resultMaxLength(), text.length()));
	}
}
