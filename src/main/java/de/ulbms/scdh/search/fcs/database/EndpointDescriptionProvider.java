package de.ulbms.scdh.search.fcs.database;

import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import io.smallrye.mutiny.Multi;
import java.util.List;

/**
 * An {@link EndpointDescriptionProvider} creates the <code>ed:EndpointDescription</code> element.<p/>
 *
 * Ideally the description of resources come from the data in the database (backend). But there could also be
 * implementations that read it from a static configuration file.
 */
public interface EndpointDescriptionProvider {

	/**
	 * Provides a batch of <code>ed:Resource</code> elements in each returned {@link Multi},
	 * representing the resources from one backend unit. A streaming service would send a package for each batch.
	 */
	Multi<List<Resource>> getAsync();
}
