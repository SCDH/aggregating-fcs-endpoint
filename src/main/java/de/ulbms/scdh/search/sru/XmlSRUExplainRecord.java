package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.sru.model.explain.Explain;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Loads the <code>&lt;sruResponse:record</codee> element nested in the explain response from a file.
 */
@ApplicationScoped
@Startup
public class XmlSRUExplainRecord {

	private static final Logger LOG = Logger.getLogger(XmlSRUExplainRecord.class);

	private final RecordDefinition recordDefinition;

	@Inject
	protected XmlSRUExplainRecord(
			@ConfigProperty(name = "sru.explain.record", defaultValue = "sru-record.xml") Path path,
			Configuration config,
			Unmarshaller unmarshaller) {
		RecordDefinition rec;
		try (InputStream in = new FileInputStream(path.toFile())) {
			Object obj = unmarshaller.unmarshal(in);
			if (obj instanceof JAXBElement<?> element && element.getValue() instanceof RecordDefinition record) {
				rec = record;
			} else {
				LOG.errorf("SRU explain record from %s is not a valid SRU record definition", path);
				rec = new RecordDefinition();
			}
		} catch (IOException | JAXBException e) {
			LOG.errorf("failed to load SRU explain record from %s: %s", path, e.getMessage());
			rec = new RecordDefinition();
		}
		this.recordDefinition = rec;
		LOG.infof("read SRU explain record from %s. Done", path);
		addEndpointData(config);
	}

	protected void addEndpointData(Configuration config) {
		recordDefinition.getRecordData().getContent().stream()
				.filter(c -> c instanceof Explain)
				.forEach(e -> {
					Explain explain = (Explain) e;
					explain.getServerInfo().setHost(config.server().host());
					explain.getServerInfo()
							.setPort(String.valueOf(config.server().port()));
				});
	}

	@Produces
	public RecordDefinition getRecordDefinition() {
		return recordDefinition;
	}
}
