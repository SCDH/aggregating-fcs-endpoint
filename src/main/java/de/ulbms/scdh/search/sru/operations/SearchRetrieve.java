package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.SRUDiagnosticContext;
import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.SearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordsDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import eu.clarin.sru.server.SRUConstants;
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
 * The {@link SearchRetrieve#searchCollect(Query, String, int, int)} method collects the responses of the
 * backend and merges them to the <code>&lt;sru:searchRetrieveResponse&gt;</code> envelope before sending it back
 * to the wire. The {@link SearchRetrieve#streamBatches(Query, String, int, int)} also fires requests to
 * all backends, but would send each response immediately to the wire, resulting in a streaming endpoint. Note,
 * however that the currently used serialization to XML based on JAXB is not suitable for streaming.<p/>
 */
// note that parametrized classes can only be declared as @Singleton
@ApplicationScoped
public class SearchRetrieve extends SearchRetrieveEmpty {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

	@Inject
	SRUDiagnosticContext diagnosticContext;

	@Inject
	@All
	List<SearchRetrieveAdapter> searchRetrieveProviders;

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> searchCollect(
			Query<?> query, String version, int startRecord, int maximumRecords) {
		LOG.debugf("searchCollect wie %s providers", searchRetrieveProviders.size());
		return Multi.createFrom()
				.iterable(searchRetrieveProviders)
				.onItem()
				.transformToMultiAndMerge(provider -> provider.searchRetrieve(query, startRecord, maximumRecords))
				.collect()
				.asList()
				.map(batches -> paginate(batches, startRecord, maximumRecords))
				.map(paginated -> toXml(paginated, query, version));
	}

	public Multi<List<JAXBElement<RecordDefinition>>> streamBatches(
			Query<?> query, String version, int startRecord, int maximumRecords) {
		return Multi.createFrom()
				.iterable(searchRetrieveProviders)
				.onItem()
				.transformToMultiAndMerge(provider -> provider.searchRetrieve(query, startRecord, maximumRecords))
				.map(resources -> paginate(List.of(resources), startRecord, maximumRecords))
				.map(resources -> {
					return batchToXml(resources)
							.map(responseFactory::createRecord)
							.toList();
				});
	}

	protected JAXBElement<SearchRetrieveResponseDefinition> toXml(
			PaginatedSruResult rs, Query<?> query, String version) {
		SearchRetrieveResponseDefinition resp = createResponse(version);
		resp.setEchoedSearchRetrieveRequest(query.echo());
		resp.setVersion(version);
		resp.setNumberOfRecords(BigInteger.valueOf(rs.totalNumberOfRecords));
		if (rs.nextRecordPosition != null) {
			resp.setNextRecordPosition(BigInteger.valueOf(rs.nextRecordPosition));
		}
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
			// add position to the output, SRU is 1-indexed
			this.resource.setRecordPosition(BigInteger.valueOf(position));
		}

		final int position;
		final RecordDefinition resource;

		public RecordDefinition getResource() {
			return resource;
		}
	}

	protected PaginatedSruResult paginate(List<SearchBatch> batches, int startRecord, int maximumRecords) {

		LOG.debugf(
				"paginating %s search batches of total hits: %s and size: %s",
				batches.size(),
				String.join(
						" ,",
						batches.stream()
								.map(SearchBatch::totalHits)
								.map(String::valueOf)
								.toList()),
				String.join(
						" ,",
						batches.stream()
								.map(SearchBatch::records)
								.map(List::size)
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
		if (fromIndex >= totalHits) {
			LOG.errorf(
					"startRecord=%s (fromIndex=%s) exceeds available hits: %s",
					startRecord, fromIndex, allFetchedRecords.size());
			// Note: Following SRU it should Diagnostic 61 ("First record position out of range")
			diagnosticContext.add(
					SRUConstants.SRU_FIRST_RECORD_POSITION_OUT_OF_RANGE, "First record position out of range");
			return new PaginatedSruResult(totalHits, null, List.of());
		}
		LOG.debugf("fromIndex %s", fromIndex);

		int toIndex = Math.min(fromIndex + maximumRecords, allFetchedRecords.size());
		LOG.debugf("fromIndex %s, toIndex %s", fromIndex, fromIndex + toIndex);
		// starting at 0 because the backends don't provide from first, but from startRecord
		List<RecordDefinition> pageSlice = allFetchedRecords.subList(0, toIndex);

		// 4. propagate 1-based <recordPosition> numbers starting with startRecord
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
