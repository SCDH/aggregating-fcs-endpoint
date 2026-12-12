package de.ulbms.scdh.search.fcs.adapter;

import io.smallrye.mutiny.Multi;

/**
 * An {@link EndpointDescriptionProvider} creates the <code>ed:EndpointDescription</code> element.<p/>
 */
public interface EndpointDescriptionProvider {

	/**
	 * Provides a batch of <code>ed:Resource</code> elements in each returned {@link Multi},
	 * representing the resources from one backend unit.
	 */
	Multi<ExplainBatch> getAsync();
}
