package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.sru.ResourceBackendMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record ResourceBackendMapping(
		Map<String, String> backendByResource,
		Map<String, List<String>> topLevelResourcesByBackend,
		Map<String, Set<String>> resourcesByBackend,
		List<Resource> resources,
		Map<String, Throwable> errors)
		implements ResourceBackendMap<Resource> {}
