package de.ulbms.scdh.search.sru;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ResourceBackendMap<T> {

	/**
	 * Returns a {@link Map} for looking up the backend for a given resource identifier.
	 */
	Map<String, String> backendByResource();

	/**
	 * Returns a list of top-level resources for a given backend.
	 */
	Map<String, List<String>> topLevelResourcesByBackend();

	/**
	 * Returns the resource PIDs for a given backend.
	 */
	Map<String, Set<String>> resourcesByBackend();

	/**
	 * Returns the list of resources in JAXB element {@link T} collected from all backends.
	 */
	List<T> resources();

	/**
	 * Returns a map that stores errors per backend.
	 */
	Map<String, Throwable> errors();
}
