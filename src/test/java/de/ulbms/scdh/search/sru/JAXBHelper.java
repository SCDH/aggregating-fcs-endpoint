package de.ulbms.scdh.search.sru;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;

public class JAXBHelper {

	public static JAXBContext createJAXBContext() throws JAXBException {
		return JAXBContext.newInstance(
				de.ulbms.scdh.search.sru.model.analysis.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.diagnostic.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.explain.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.facets.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.response.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.scan.ObjectFactory.class,
				de.ulbms.scdh.search.sru.model.xcql.ObjectFactory.class,
				de.ulbms.scdh.search.fcs.model.advanced.ObjectFactory.class,
				de.ulbms.scdh.search.fcs.model.endpoint.ObjectFactory.class,
				de.ulbms.scdh.search.fcs.model.hits.ObjectFactory.class,
				de.ulbms.scdh.search.fcs.model.resource.ObjectFactory.class);
	}
}
