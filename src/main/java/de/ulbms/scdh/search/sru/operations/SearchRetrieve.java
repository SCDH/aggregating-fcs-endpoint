package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUException;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import de.ulbms.scdh.search.sru.query.QueryParser;
import io.quarkus.arc.All;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jboss.logging.Logger;

/***
 *
 *
 * @typeParam <R> the type of the records returned by the searchRetrieve operation.
 */
// @RequestScoped
public class SearchRetrieve {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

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

	@Inject
	Configuration.SRU sruConfig;

	@Inject
	@All
	List<QueryParser<?>> queryParsers;

	protected ObjectFactory responseFactory = new ObjectFactory();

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

		return new PaginatedSruResult(totalHits, nextRecordPosition, positionedRecords);
	}
}
