package de.ulbms.scdh.search.sru;

import java.util.List;
import java.util.Map;

public interface ResourceBackendMap<T> {

	/**
	 * Returns a {@link Map} for looking up the backend for a given resource identifier.
	 */
	Map<String, String> backendByResource();

	List<T> resources();

	Map<String, Throwable> errors();
}
