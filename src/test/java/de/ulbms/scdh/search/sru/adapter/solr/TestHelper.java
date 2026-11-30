package de.ulbms.scdh.search.sru.adapter.solr;

import java.util.List;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;

public class TestHelper {

	public static SolrDocumentList mockedDocs() {
		SolrDocumentList docs = new SolrDocumentList();
		// fill docs
		SolrDocument doc0 = new SolrDocument();
		docs.setNumFound(1);
		doc0.setField("id", "dio.project-1.article-13.setion-182.item-280");
		doc0.setField("fcs-pid", "dio.project-1");
		doc0.setField("fcs-pid-and-ancestors", List.of("dio.project-1"));
		doc0.setField(
				"fcs-dataview-hits",
				"Die hochrechteckige Platte wurde im Juni 2005 im Bereich Fischmarkt/Semlower Tor gefunden. Sie ist an der oberen Schmalseite geringfügig verkürzt, weshalb die ursprünglich dort angebrachte Schriftleiste fehlt. ");
		doc0.setField("fcs-landing-page-uri", "https://dio.de/280/");
		docs.add(doc0);
		return docs;
	}

	public static NamedList<Object> mockHighlighting() {
		NamedList<Object> hl = new SimpleOrderedMap<>();
		NamedList<Object> hl1 = new SimpleOrderedMap<>();
		hl1.add(
				"fcs-dataview-hits",
				List.of(
						"Die hochrechteckige Platte wurde im Juni 2005 im Bereich <hits:Hit>Fischmarkt</hits:Hit>/Semlower Tor gefunden."));
		hl.add("dio.project-1.article-13.setion-182.item-280", hl1);
		return hl;
	}
}
