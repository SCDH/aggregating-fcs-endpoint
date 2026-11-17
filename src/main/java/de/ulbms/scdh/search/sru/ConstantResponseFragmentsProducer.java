package de.ulbms.scdh.search.sru;

import de.ulbms.scdh.search.sru.config.SRU;
import de.ulbms.scdh.search.sru.config.Server;
import de.ulbms.scdh.search.sru.model.explain.*;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordXMLEscapingDefinition;
import de.ulbms.scdh.search.sru.model.response.StringOrXmlFragmentDefinition;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

/**
 * A component that produces the parts of SRU responses that come from the configuration and implementation data space,
 * which means, that they are static.
 */
@ApplicationScoped
public class ConstantResponseFragmentsProducer {

	@Inject
	SRU sru;

	@Inject
	Server server;

	@Inject
	de.ulbms.scdh.search.sru.config.Explain.IndexInfo.Set setConfig;

	@Inject
	de.ulbms.scdh.search.sru.config.Explain.DatabaseInfo databaseInfoConfig;

	ObjectFactory responseFactory = new ObjectFactory();

	de.ulbms.scdh.search.sru.model.explain.ObjectFactory explainFactory =
			new de.ulbms.scdh.search.sru.model.explain.ObjectFactory();

	/**
	 * A producer for the <code>sruResponse:record</code> Element.
	 * @return The almost static {@link RecordDefinition} for the endpoint.
	 */
	@Produces
	public RecordDefinition provideRecordDefinition() {

		RecordDefinition record = responseFactory.createRecordDefinition();
		record.setRecordSchema(sru.recordSchema());
		record.setRecordXMLEscaping(RecordXMLEscapingDefinition.XML);

		StringOrXmlFragmentDefinition recordData = new StringOrXmlFragmentDefinition();
		recordData.getContent().add(provideExplain());
		recordData.getContent().add(provideIndexInfo());
		recordData.getContent().add(provideDatabaseInfo());
		record.setRecordData(recordData);
		return record;
	}

	public Explain provideExplain() {
		Explain explain = explainFactory.createExplain();
		explain.setServerInfo(provideServerInfo());
		return explain;
	}

	public ServerInfo provideServerInfo() {
		ServerInfo serverInfo = explainFactory.createServerInfo();
		serverInfo.setHost(server.host());
		serverInfo.setPort(String.valueOf(server.port()));
		DatabaseDefinition databaseDefinition = new DatabaseDefinition();
		databaseDefinition.setValue(server.database());
		serverInfo.setDatabase(databaseDefinition);
		return serverInfo;
	}

	public DatabaseInfo provideDatabaseInfo() {
		DatabaseInfo databaseInfo = explainFactory.createDatabaseInfo();
		databaseInfoConfig.title().forEach((k, v) -> {
			StringPlusCodesPlusPrimaryPlusLang t = new StringPlusCodesPlusPrimaryPlusLang();
			t.setLang(k);
			t.setPrimary(TrueOrFalse.fromValue(v.getOrDefault("primary", "False")));
			t.setValue(v.getOrDefault("title", "missing"));
			databaseInfo.getTitle().add(t);
		});
		databaseInfoConfig.description().forEach((k, v) -> {
			StringPlusCodesPlusPrimaryPlusLang t = new StringPlusCodesPlusPrimaryPlusLang();
			t.setLang(k);
			t.setPrimary(TrueOrFalse.fromValue(v.getOrDefault("primary", "False")));
			t.setValue(v.getOrDefault("title", "missing"));
			databaseInfo.getDescription().add(t);
		});
		//        databaseInfoConfig.author().forEach((k, v) -> {
		//            StringPlusPrimaryPlusLang t = new StringPlusPrimaryPlusLang();
		//            t.setLang(k);
		//            t.setPrimary(TrueOrFalse.fromValue(v.getOrDefault("primary", "False")));
		//            t.setValue(v.getOrDefault("title", "missing"));
		//            databaseInfo.getAuthorOrContactOrExtent().add(new JAXBElement<StringPlusPrimaryPlusLang>(t));
		//        });
		return databaseInfo;
	}

	public IndexInfo provideIndexInfo() {
		IndexInfo indexInfo = explainFactory.createIndexInfo();
		SetDefinition setDefinition = explainFactory.createSetDefinition();
		setDefinition.setIdentifier(setConfig.identifier());
		setDefinition.setName(setConfig.name());
		setConfig.title().forEach((k, v) -> {
			StringPlusPrimaryPlusLang t = explainFactory.createStringPlusPrimaryPlusLang();
			t.setLang(k);
			t.setPrimary(TrueOrFalse.fromValue(v.getOrDefault("primary", "False")));
			t.setValue(v.getOrDefault("title", "missing"));
			setDefinition.getTitle().add(t);
		});
		indexInfo.getSetOrIndexOrSortKeyword().add(setDefinition);
		return indexInfo;
	}
}
