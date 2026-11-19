package de.ulbms.scdh.search.fcs.database.config;

import de.ulbms.scdh.search.fcs.database.EndpointDescriptionProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import io.quarkus.runtime.Startup;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.io.*;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * The {@link XmlEndpointDescription} is an {@link EndpointDescriptionProvider} that reads an endpoint
 * description form am XML file at startup. It is a static provider of FCS top-level resources.
 */
@Startup
@ApplicationScoped
public class XmlEndpointDescription implements EndpointDescriptionProvider {

	private static final Logger LOG = Logger.getLogger(XmlEndpointDescription.class);

	private final List<Resource> resources = new CopyOnWriteArrayList<>();

	protected XmlEndpointDescription(
			@ConfigProperty(name = "fcs.endpoint-description", defaultValue = "endpoint-description.xml") Path path,
			Unmarshaller unmarshaller) {
		try (InputStream in = new FileInputStream(path.toFile())) {
			Object obj = unmarshaller.unmarshal(in);
			if (obj instanceof JAXBElement<?> jaxbElement) {
				if (jaxbElement.getValue() instanceof EndpointDescription endpointDescription) {
					setResources(endpointDescription, path);
				} else {
					LOG.errorf("%s contains no valid endpoint description", path);
				}
			} else if (obj instanceof EndpointDescription endpointDescription) {
				setResources(endpointDescription, path);
			} else {
				LOG.errorf("No endpoint description found in %s: %s", path, obj.getClass());
			}
		} catch (JAXBException | IOException e) {
			LOG.errorf("failed to read endpoint descriptions from %s: %s", path, e.getMessage());
		}
	}

	private void setResources(EndpointDescription endpointDescription, Path path) {
		resources.addAll(endpointDescription.getResources().getResource());
		LOG.debugf(
				"Resources from %s: %s",
				path, resources.stream().map(Resource::getPid).reduce(String::concat));
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Multi<List<Resource>> getAsync() {
		return Uni.createFrom().item(resources).toMulti();
	}
}
