package de.ulbms.scdh.search.fcs;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.model.explain.DatabaseDefinition;
import de.ulbms.scdh.search.sru.model.explain.ServerInfo;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * This bean provides the <code>&lt;zr:serverInfo&gt;</code>, which is most import for client autoconfiguration.
 *
 * <blockquote>
 *     The Explain document MUST contain a <code>6lt;serverInfo</code> element with <code>&lt;host&gt;</code>,
 *     <code>6lt;port</code> and <code>&lt;database&gt;</code> subelements. An HTTP URL constructed from the
 *     <code>&lt;host&gt;</code>, <code>6lt;port</code> and <code>&lt;database&gt;</code> elements MUST provide
 *     a sufficient base URL from which Explain and SearchRetrieve URLs can be built.
 * </blockquote>
 * <a href="https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part7-explain/searchRetrieve-v1.0-os-part7-explain.html#_Toc313548553">SRU explain specs, section 4</a>.
 */
@ApplicationScoped
public class ServerInfoProvider {

	/**
	 * This is the path to the endpoint.
	 */
	public static final String SERVER_DATABASE = "fcs";

	final Configuration config;

	public ServerInfoProvider(Configuration config) {
		this.config = config;
	}

	@Produces
	public ServerInfo getServerInfo() {
		ServerInfo serverInfo = new ServerInfo();
		serverInfo.setHost(config.server().host());
		serverInfo.setPort(String.valueOf(config.server().port()));
		DatabaseDefinition databaseDefinition = new DatabaseDefinition();
		databaseDefinition.setValue(SERVER_DATABASE);
		serverInfo.setDatabase(databaseDefinition);
		return serverInfo;
	}
}
