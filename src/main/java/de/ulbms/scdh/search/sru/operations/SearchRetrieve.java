package de.ulbms.scdh.search.sru.operations;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.SRUException;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.Query;
import de.ulbms.scdh.search.sru.query.QueryParser;
import io.quarkus.arc.All;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import java.util.List;
import org.jboss.logging.Logger;

@RequestScoped
public class SearchRetrieve {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

	@Inject
	Configuration.SRU sruConfig;

	@Inject
	@All
	List<QueryParser<?>> queryParsers;

	protected ObjectFactory responseFactory = new ObjectFactory();

	public SearchRetrieveResponseDefinition createResponse() {
		SearchRetrieveResponseDefinition responseDefinition = responseFactory.createSearchRetrieveResponseDefinition();
		responseDefinition.setVersion(sruConfig.version());
		return responseDefinition;
	}

	protected Query<?> parse(String queryType, String version, String rwwQuery) {
		LOG.infof("query parsers: %s", queryParsers.size());

		Query<?> query = null;
		for (QueryParser<?> parser : queryParsers) {
			if (queryType.equals(parser.getQueryType())) {
				query = parser.parse(version, rwwQuery);
				break;
			}
		}
		if (query == null) {
			LOG.infof("unknown query type: %s", queryType);
			throw new SRUException("unknown query parser: " + queryType, 10);
		}
		return query;
	}
}
