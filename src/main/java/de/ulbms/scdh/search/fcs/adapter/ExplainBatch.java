package de.ulbms.scdh.search.fcs.adapter;

import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * An {@link ExplainBatch} record is an immutable container for a backend's response to a <code>explain</code> request.
 * It serves the mapping of resource PIDs to backends and for making the endpoint's response for a <code>explain</code>
 * operation.
 * @param backend - the name of the backend as used in the configuration
 * @param pids - a sets of PIDs of the resources present on the backend
 * @param resources - a list of resources in <code>&lt;fcs:Resource&gt;</code> elements ready for serialization with JAXB
 * @param error - optionally a {@link Throwable} caught when requesting the backend
 */
public record ExplainBatch(String backend, Set<String> pids, List<Resource> resources, Optional<Throwable> error) {}
