package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUException;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordsDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import de.ulbms.scdh.search.sru.query.QueryParser;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.jboss.logging.Logger;

/**
 * The {@link SearchRetrieve} bean actually does the <code>searchRetrieve</code> operation. It therefore fires
 * requests on each backend in asynchronously in parallel {@link Uni}-based pipelines.<p/>
 *
 * The {@link SearchRetrieve#searchCollect(String, String, String, int, int)} method collects the responses of the
 * backend and merges them to the <code>&lt;sru:searchRetrieveResponse&gt;</code> envelope before sending it back
 * to the wire. The {@link SearchRetrieve#streamBatches(String, String, String, int, int)} also fires requests to
 * all backends, but would send each response immediately to the wire, resulting in a streaming endpoint. Note,
 * however that the currently used serialization to XML based on JAXB is not suitable for streaming.<p/>
 *
 *
 */
@ApplicationScoped
public class SearchRetrieve {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

	@Inject
	Configuration.SRU sruConfig;

	@Inject
	@All
	List<QueryParser<?>> queryParsers;

	@Inject
	@All
	List<SearchRetrieveAdapter> searchRetrieveProviders;

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> searchCollect(
			String rawQuery, String queryType, String version, int startRecord, int maximumRecords) {

		Query<?> query = parse(queryType, version, rawQuery);

		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			return Multi.createFrom()
					.iterable(searchRetrieveProviders)
					.onItem()
					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
					.collect()
					.asList()
					.map(batches -> paginate(batches, startRecord, maximumRecords))
					.map(paginated -> toXml(paginated, cqlQuery));
		} else {
			LOG.debugf("query type %s requested", queryType);
			return emptyResult(query);
		}
	}

	public Multi<List<JAXBElement<RecordDefinition>>> streamBatches(
			String rawQuery, String queryType, String version, int startRecord, int maximumRecords) {

		Query<?> query = parse(queryType, version, rawQuery);

		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			return Multi.createFrom()
					.iterable(searchRetrieveProviders)
					.onItem()
					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
					.map(resources -> paginate(List.of(resources), startRecord, maximumRecords))
					.map(resources -> {
						return batchToXml(resources)
								.map(responseFactory::createRecord)
								.toList();
					});
		} else {
			LOG.debugf("query type %s requested", queryType);
			return Uni.createFrom()
					.item(List.of(responseFactory.createRecord(new RecordDefinition())))
					.toMulti();
		}
	}

	protected JAXBElement<SearchRetrieveResponseDefinition> toXml(PaginatedSruResult rs, Query<?> query) {
		SearchRetrieveResponseDefinition resp = createResponse();
		resp.setEchoedSearchRetrieveRequest(query.echo());
		resp.setVersion("2.0"); // TODO
		resp.setNumberOfRecords(BigInteger.valueOf(rs.totalNumberOfRecords));
		RecordsDefinition records = new RecordsDefinition();
		resp.setRecords(records);
		records.getRecord()
				.addAll(rs.getRecords().stream()
						.map(PositionedRecord::getResource)
						.toList());
		return responseFactory.createSearchRetrieveResponse(resp);
	}

	ObjectFactory responseFactory = new ObjectFactory();

	protected Stream<RecordDefinition> batchToXml(PaginatedSruResult rs) {
		return rs.getRecords().stream().map(r -> {
			RecordDefinition record = new RecordDefinition();
			// TODO
			// record.setRecordData(r);
			return record;
		});
	}

	protected Uni<JAXBElement<SearchRetrieveResponseDefinition>> emptyResult(Query<?> query) {
		return Uni.createFrom().item(createResponse()).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}

	public class PaginatedSruResult {
		protected PaginatedSruResult(
				long totalNumberOfRecords, Integer nextRecordPosition, List<PositionedRecord> records) {
			this.totalNumberOfRecords = totalNumberOfRecords;
			this.nextRecordPosition = nextRecordPosition;
			this.records = records;
		}

		final long totalNumberOfRecords;
		final Integer nextRecordPosition; // null, when there are no hits
		final List<PositionedRecord> records;

		public List<PositionedRecord> getRecords() {
			return records;
		}
	}

	public class PositionedRecord {
		protected PositionedRecord(int position, RecordDefinition resource) {
			this.position = position;
			this.resource = resource;
		}

		final int position;
		final RecordDefinition resource;

		public RecordDefinition getResource() {
			return resource;
		}
	}

	public SearchRetrieveResponseDefinition createResponse() {
		SearchRetrieveResponseDefinition responseDefinition = responseFactory.createSearchRetrieveResponseDefinition();
		responseDefinition.setVersion(sruConfig.version());
		return responseDefinition;
	}

	protected Query<?> parse(String queryType, String version, String rwwQuery) {
		LOG.infof("query parsers: %s", queryParsers.size());

		Query<?> query = null;
		for (QueryParser<?> parser : queryParsers) {
			if (queryType.equals(parser.getQueryType())) {
				query = parser.parse(version, rwwQuery);
				break;
			}
		}
		if (query == null) {
			LOG.infof("unknown query type: %s", queryType);
			throw new SRUException("unknown query parser: " + queryType, 10);
		}
		return query;
	}

	protected PaginatedSruResult paginate(List<SearchBatch> batches, int startRecord, int maximumRecords) {

		LOG.debugf(
				"paginating %s search batches of sizes: %s",
				batches.size(),
				String.join(
						" ,",
						batches.stream()
								.map(SearchBatch::totalHits)
								.map(String::valueOf)
								.toList()));

		// 1. sum up all hits from all backends for <sruResponse:numberOfRecords>
		long totalHits = batches.stream().mapToLong(SearchBatch::totalHits).sum();

		// Edge Case: 0 hits or maximumRecords == 0 (Client only asks for hits!)
		if (totalHits == 0 || maximumRecords <= 0) {
			return new PaginatedSruResult(totalHits, null, List.of());
		}

		// 2. sort batches deterministically, so page 1 and page 2 stay consistent
		List<RecordDefinition> allFetchedRecords = batches.stream()
				.sorted(Comparator.comparing(SearchBatch::sortKey))
				.flatMap(batch -> batch.records().stream())
				.toList();

		// 3. SRU 1-based startRecord to 0-based Java-Index
		int fromIndex = Math.max(0, startRecord - 1);

		// if startRecord exceeds available hits
		if (fromIndex >= allFetchedRecords.size()) {
			// Note: Following SRU it should Diagnostic 61 ("First record position out of range")
			return new PaginatedSruResult(totalHits, null, List.of());
		}

		int toIndex = Math.min(fromIndex + maximumRecords, allFetchedRecords.size());
		List<RecordDefinition> pageSlice = allFetchedRecords.subList(fromIndex, toIndex);

		// 4. propagate 1-based <recordPosition> numbers
		List<PositionedRecord> positionedRecords = new ArrayList<>(pageSlice.size());
		for (int i = 0; i < pageSlice.size(); i++) {
			int sruPosition = startRecord + i; // 1-basiert!
			positionedRecords.add(new PositionedRecord(sruPosition, pageSlice.get(i)));
		}

		// 5. optional: calculate <nextRecordPosition> (SRU 1.2 / 2.0)
		int nextPosCandidate = startRecord + positionedRecords.size();
		Integer nextRecordPosition = (nextPosCandidate <= totalHits) ? nextPosCandidate : null;

		LOG.debugf("returning paginated SRU results with %s positioned records", positionedRecords.size());
		return new PaginatedSruResult(totalHits, nextRecordPosition, positionedRecords);
	}
}
