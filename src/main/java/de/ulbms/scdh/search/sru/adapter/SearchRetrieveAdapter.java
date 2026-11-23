package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.adapter.solr.SolrSearchRetrieveAdapter;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import io.smallrye.mutiny.Multi;

/**
 * Implementations of the {@link SolrSearchRetrieveAdapter} are the workhorses of the SRU <code>searchRetrieve</code>
 * operation.<p/>
 *
 * The {@link SearchRetrieveAdapter#asyncBasicSearch(CQLQueryParser.CQLQuery)} has to 1. translate the SRU request to
 * a language that the backend understands, then 2. dispatch the query to the backend, 3. receive its response, 4.
 * translate it back to SRU XML and to return the resulting {@link SearchBatch} record back to the calling
 * {@link de.ulbms.scdh.search.sru.operations.SearchRetrieve} operation bean.<p/>
 *
 * An implementing bean <em>SHOULD</em> call the backend in a non-blocking way, so that the service stays reactive.
 * The use of Mutiny pipelines is highly recommended to achieve this.<p/>
 *
 * Non-fatal issues in the sense of
 * <a href="https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part3-sru2.0/searchRetrieve-v1.0-os-part3-sru2.0.html#_Toc324162462">SRU Diagnostics</a>,
 * that occur during processing, should be added to the {@link de.ulbms.scdh.search.sru.SRUDiagnosticContext},
 * which can easily be injected to implementing beans.<p/>
 *
 * Some protocol extensions require additional parameters for processing a request, e.g. FCS' <code>x-fcs-context</code>.
 * Such parameters do not need to be passed into the <code>asyncSearchBasic</code> method. Instead, they can be
 * propagated to an implementor by injecting {@link jakarta.ws.rs.core.UriInfo} or similar techniques. See
 * {@link de.ulbms.scdh.search.fcs.database.solr.FcsSolrSearchRetrieveAdapter} for an example.<p/>
 *
 * Adding a new backend type requires implementing this interface at minimum. It's not obligatory to make use of the
 * other interfaces for {@link QueryBuilder} and {@link DataView}, but it can help structuring code.
 */
public interface SearchRetrieveAdapter {

	/**
	 * Runs a basic search against a backend.
	 * @param query - the parsed CQL query
	 * @return A {@link SearchBatch} with a list <code>sruResponse:Record</code> elements and additional data from the search
	 */
	Multi<SearchBatch> asyncBasicSearch(Query<?> query);

	// Multi<SearchBatch> asyncBasicSearch(Query<T> query);
}
