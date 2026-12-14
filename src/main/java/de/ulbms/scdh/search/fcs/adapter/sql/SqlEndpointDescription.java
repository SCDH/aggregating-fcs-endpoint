package de.ulbms.scdh.search.fcs.adapter.sql;

import de.ulbms.scdh.search.fcs.adapter.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.adapter.ExplainBatch;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.I18NString;
import de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.sru.DataViewLookup;
import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.adapter.DataView;
import de.ulbms.scdh.search.sru.adapter.sql.SqlBackendRegistry;
import de.ulbms.scdh.search.sru.adapter.sql.SqlConfigMapping;
import de.ulbms.scdh.search.sru.adapter.sql.SqlDiagnosticMapper;
import io.quarkus.arc.properties.IfBuildProperty;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.vertx.mutiny.sqlclient.Row;
import io.vertx.mutiny.sqlclient.RowSet;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeoutException;
import org.jboss.logging.Logger;

@ApplicationScoped
@IfBuildProperty(name = "sru.sql.enabled", stringValue = "true")
public class SqlEndpointDescription implements EndpointDescriptionProvider {

	private static final Logger LOG = Logger.getLogger(SqlEndpointDescription.class);

	final SqlBackendRegistry backends;
	final SRUDiagnosticContext diagnosticContext;
	final SqlDiagnosticMapper diagnosticMapper;
	final Instance<DataView<RowSet<Row>, SqlConfigMapping.Backend>> dataViews;
	final DataViewLookup dataViewLookup;

	@Inject
	public SqlEndpointDescription(
			SqlBackendRegistry backends,
			SRUDiagnosticContext diagnosticContext,
			SqlDiagnosticMapper diagnosticMapper,
			Instance<DataView<RowSet<Row>, SqlConfigMapping.Backend>> dataViews,
			DataViewLookup dataViewLookup) {
		this.backends = backends;
		this.diagnosticContext = diagnosticContext;
		this.diagnosticMapper = diagnosticMapper;
		this.dataViews = dataViews;
		this.dataViewLookup = dataViewLookup;
	}

	private final ObjectFactory endpointDescriptionObjectFactory = new ObjectFactory();

	@Override
	public Multi<ExplainBatch> getAsync() {
		LOG.debugf(
				"getting endpoint descriptions from %s SQL backends",
				backends.getAll().size());
		return Multi.createFrom().iterable(backends.getAll()).onItem().transformToUniAndMerge(this::executeSingle);
	}

	private Uni<ExplainBatch> executeSingle(SqlBackendRegistry.SqlTarget target) {
		String sql = target.config().recordSearch().cte().orElse("") + "SELECT "
				+ target.config().recordSearch().select() + " FROM "
				+ target.config().recordSearch().table();
		LOG.debugf("SQL for record query in %s datasource: %s", target.name(), sql);
		return target.backend()
				.query(sql)
				.execute()
				.ifNoItem()
				.after(Duration.ofMillis(target.config().timeout()))
				.failWith(TimeoutException::new)
				.onItem()
				.transform(rows -> toBatch(rows, target))
				.onFailure()
				.invoke(e -> diagnosticContext.addAll(diagnosticMapper.map(target.name(), e)))
				.onFailure()
				.recoverWithItem(e -> new ExplainBatch(target.name(), Set.of(), List.of(), Optional.of(e)));
	}

	private ExplainBatch toBatch(RowSet<Row> rows, SqlBackendRegistry.SqlTarget target) {
		LOG.debugf("converting SQL response to batch");
		SqlConfigMapping.ResultSpec resultSpec = target.config().recordSpec();
		// used to type cast parent and id column:
		Class<?> parentType = SqlConfigMapping.ResultSpec.toClass(resultSpec.parentType());
		// initialize values for batch
		List<Resource> resources = new ArrayList<>();
		Set<String> pids = new HashSet<>();
		// for reconstructing the tree:
		Map<String, Resource> tree = new HashMap<>();
		for (var row : rows) {
			Resource resource = new Resource();
			String pid = row.getString(resultSpec.pid());
			pids.add(pid);
			resource.setPid(pid);
			resource.setAvailableDataViews(availableDataViews());
			if (!target.config().hasNestedRecords()) {
				resources.add(resource);
			} else {
				// parent column and the column that parent refers to, 'id' in most times
				String parent = String.valueOf(row.get(parentType, resultSpec.parent()));
				String parentForeign = String.valueOf(row.get(parentType, resultSpec.parentForeign()));
				// register in tree
				tree.put(parentForeign, resource);
				if (parent == null || parent.isBlank() || "null".equals(parent)) {
					// is top-level resource
					LOG.debugf("%s backend: top-level resource '%s'", target.name(), pid);
					resources.add(resource);
				} else {
					if (!tree.containsKey(parent)) {
						LOG.errorf(
								"%s backend: missing parent '%s' for resource '%s'. Badly sorted?",
								target.name(), parent, pid);
						// make this a top-level resource
						resources.add(resource);
					} else {
						// add to parent resource
						LOG.debugf("%s backend: nesting resource '%s' into '%s'", target.name(), pid, parent);
						Resource parentResource = tree.get(parent);
						if (parentResource.getResources() == null) {
							parentResource.setResources(endpointDescriptionObjectFactory.createResources());
						}
						tree.get(parent).getResources().getResource().add(resource);
					}
				}
			}
			resource.setLandingPageURI(row.getString(resultSpec.ref()));
			resource.getTitle()
					.addAll(addMeta(
							row, resultSpec.title(), resultSpec.titleLang(), resultSpec.titleIsArray(), resultSpec));
			resource.getInstitution()
					.addAll(addMeta(
							row,
							resultSpec.institution(),
							resultSpec.institutionLang(),
							resultSpec.institutionIsArray(),
							resultSpec));
			resource.getDescription()
					.addAll(addMeta(
							row,
							resultSpec.description(),
							resultSpec.descriptionLang(),
							resultSpec.descriptionIsArray(),
							resultSpec));
			if (row.getColumnIndex(resultSpec.languages()) >= 0) {
				if (resultSpec.languagesIsArray()) {
					resource.getLanguages()
							.getLanguage()
							.addAll(Arrays.stream(row.getArrayOfStrings(resultSpec.languages()))
									.toList());
				} else {
					resource.getLanguages().getLanguage().add(row.getString(resultSpec.languages()));
				}
			}
		}
		return new ExplainBatch(target.name(), pids, resources, Optional.empty());
	}

	private List<I18NString> addMeta(
			Row row, String column, String columnLang, boolean isArray, SqlConfigMapping.ResultSpec resultSpec) {
		if (isArray) {
			List<I18NString> ms = new ArrayList<>();
			String[] values = row.getArrayOfStrings(column);
			String[] languages = {};
			if (row.getColumnIndex(columnLang) >= 0) {
				languages = row.getArrayOfStrings(columnLang);
			}
			int j;
			int ls = languages.length;
			for (j = 0; j < values.length; j++) {
				I18NString s = new I18NString();
				s.setValue(values[j]);
				if (j < ls) {
					s.setLang(languages[j]);
				} else {
					s.setLang(resultSpec.defaultLanguage());
				}
				ms.add(s);
			}
			return ms;
		} else {
			I18NString s = new I18NString();
			s.setValue(row.getString(column));
			if (row.getColumnIndex(columnLang) >= 0) {
				s.setLang(row.getString(columnLang));
			} else {
				s.setLang(resultSpec.defaultLanguage());
			}
			return List.of(s);
		}
	}

	private Resource.AvailableDataViews availableDataViews() {
		Resource.AvailableDataViews dvs = new Resource.AvailableDataViews();
		for (var dataView : dataViews) {
			Optional<EndpointDescription.SupportedDataViews.SupportedDataView> dv =
					dataViewLookup.getSupportedDataView(dataView.identifier());
			dv.ifPresent(supportedDataView -> dvs.getRef().add(supportedDataView));
		}
		return dvs;
	}
}
