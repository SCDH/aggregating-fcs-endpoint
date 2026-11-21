package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUCharacterEscapeHandler;
import io.quarkus.jaxb.runtime.JaxbContextCustomizer;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.PropertyException;
import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;

/**
 * In Quarkus, a customized {@link JaxbContextCustomizer} is the way to customize the JAXB marshaller.
 * This CDI bean is evaluated by the internal Marshaller.
 */
@Singleton
public class XMLOutputCustomizer implements JaxbContextCustomizer {

	@Inject
	Configuration config;

	/**
	 * This method customizes the marshaller.
	 */
	@Override
	public void customizeMarshaller(Marshaller marshaller) throws PropertyException {
		// indentation
		marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, config.xml().indent());
		// namespace prefixes
		marshaller.setProperty("org.glassfish.jaxb.namespacePrefixMapper", new NamespacePrefixMapper() {
			@Override
			public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
				return switch (namespaceUri) {
					case "http://docs.oasis-open.org/ns/search-ws/sruResponse" -> "sruResponse";
					case "http://docs.oasis-open.org/ns/search-ws/diagnostic" -> "diag";
					case "http://docs.oasis-open.org/ns/search-ws/facetedResults" -> "facet";
					case "http://docs.oasis-open.org/ns/search-ws/searchResultAnalysis" -> "sra";
					case "http://docs.oasis-open.org/ns/search-ws/xcql" -> "xcql";
					case "http://docs.oasis-open.org/ns/search-ws/scan" -> "scan";
					case "http://clarin.eu/fcs/endpoint-description" -> "ed";
					case "http://explain.z3950.org/dtd/2.0/" -> "zilog";
					case "http://clarin.eu/fcs/dataview/advanced" -> "adv";
					case "http://clarin.eu/fcs/resource" -> "fcs";
					case "http://clarin.eu/fcs/dataview/hits" -> "hits";
					default -> suggestion;
				};
			}
		});
		// do not escape highlighted hits
		if (config.xml().customEscape() && config.searchRetrieve().highlighting()) {
			marshaller.setProperty(
					"org.glassfish.jaxb.characterEscapeHandler",
					new SRUCharacterEscapeHandler(
							config.searchRetrieve().highlightingPre(),
							config.searchRetrieve().highlightingPost()));
		}
	}
}
