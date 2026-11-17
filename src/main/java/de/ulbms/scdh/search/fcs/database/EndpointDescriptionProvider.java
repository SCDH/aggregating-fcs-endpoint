package de.ulbms.scdh.search.fcs.database;

import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import io.smallrye.mutiny.Uni;

/**
 * An {@link EndpointDescriptionProvider} creates the <code>ed:EndpointDescription</code> element.<p/>
 *
 * Ideally the description of resources come from the data in the database (backend). But there could also be
 * implementations that read it from a static configuration file.
 */
public interface EndpointDescriptionProvider {

	/**
	 * Provides the actual <code>ed:EndpointDescription</code> element.
	 */
	Uni<EndpointDescription> getAsync();
}
