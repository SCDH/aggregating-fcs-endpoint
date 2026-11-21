package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import java.util.List;

/**
 * A {@link SearchBatch} is a record of search results returned form a backend.
 * @param sortKey - For deterministic order, e.g. the resource PID or the backend collection name
 * @param totalHits - Solr numFound / OpenSearch hits.total.value
 * @param records - A list of hits transformed to {@link RecordDefinition} records (i.e. <code>sruResponse:record</code>
 *                elements)
 */
public record SearchBatch(String sortKey, long totalHits, List<RecordDefinition> records) {}
