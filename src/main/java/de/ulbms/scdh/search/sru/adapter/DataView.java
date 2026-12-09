package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.SearchBatch;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import java.util.List;

/**
 * Conceptionally a {@link DataView}, in SRU also known as record schema, is the representation of a search item.<p/>
 *
 * A {@link DataView} offers a method to make a {@link RecordDefinition}, which is a <code>sruResponse:record</code>
 * element.
 *
 * @param <T> - the data type returned from a backend, that can be transformed
 * @param <P> - an optional configuration passed to the transformation process
 */
public interface DataView<T, P> {

	/**
	 * Returns the identifier of representation type, that this data view can produce.
	 */
	String uri();

	/**
	 * Short identifier for this dataview. This can be used by clients to request a dataview.
	 */
	String identifier();

	/**
	 * Content-Type associated with this dataview.
	 */
	String type();

	/**
	 * Returns the type of input from the backend, that the data view can consume.
	 */
	Class<T> forInput();

	/**
	 * This does the actual transformation.
	 * @param item - the query response with all the matches
	 * @param configuration - the backend configuration
	 * @param query - the parsed query, which may be required for highlighting etc.
	 */
	SearchBatch toBatch(T item, P configuration, Query<?> query);

	/**
	 * This does the actual transformation.
	 * @param item - the query response with all the matches
	 * @param configuration - the backend configuration
	 * @param query - the parsed query, which may be required for highlighting etc.
	 * @return a sequence of <code>&lt;sru:Record&gt;</code> elements
	 */
	List<RecordDefinition> toXml(T item, P configuration, Query<?> query);
}
