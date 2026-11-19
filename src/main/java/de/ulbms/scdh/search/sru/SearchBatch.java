package de.ulbms.scdh.search.sru;

import java.util.List;

public record SearchBatch<T>(

		/*
		For deterministic order, e.g. the resource PID or the backend collection name
		*/
		String sortKey,

		/*
		 * Solr numFound / OpenSearch hits.total.value
		 */
		long totalHits,

		/*
		 * The hits transformed to records of a dataview
		 */
		List<T> records) {}
