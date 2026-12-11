package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.sru.ResourceBackendMap;
import java.util.List;
import java.util.Map;

public record ResourceBackendMapping(
		Map<String, String> backendByResource, List<Resource> resources, Map<String, Throwable> errors)
		implements ResourceBackendMap<Resource> {}
