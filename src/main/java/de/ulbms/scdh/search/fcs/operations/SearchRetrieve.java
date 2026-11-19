package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.endpoint.Resource;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordsDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Request;
import jakarta.xml.bind.JAXBElement;
import java.util.List;
import org.jboss.logging.Logger;

@RequestScoped
public class SearchRetrieve extends de.ulbms.scdh.search.sru.operations.SearchRetrieve {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

	@Inject
	@All
	List<SearchRetrieveProvider> searchRetrieveProviders;

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> asyncSearchRetrieve(
			Request request, String rawQuery, String queryType, String version) {

		Query<?> query = parse(queryType, version, rawQuery);

		String resourceId = ""; // TODO: where is this passed in? Its from config,
		// and suitable for iterating over databases. It may also be passed in from the request?

		// 1. trigger async methods in alls providers
		List<Uni<List<ResourceType>>> unis;
		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			unis = searchRetrieveProviders.stream()
					.map(p -> p.asyncBasicSearch(cqlQuery, resourceId))
					.toList();
		} else {
			LOG.debugf("query type %s requested", queryType);
			return emptyResult(query);
		}
		// 2. handling of edge cases
		if (unis.isEmpty()) {
			return emptyResult(query);
		}
		// 3. combine all Unis concurrently and flatten the result
		return Uni.combine()
				.all()
				.unis(unis)
				.with(results -> results.stream()
						.map(result -> (List<Resource>) result)
						.flatMap(List::stream)
						.toList())
				.map(rs -> {
					// 4. put parts of the endpoint description together
					SearchRetrieveResponseDefinition resp = super.createResponse();
					resp.setEchoedSearchRetrieveRequest(query.echo());
					RecordsDefinition records = new RecordsDefinition();
					resp.setRecords(records);
					rs.forEach(r -> {
						RecordDefinition record = new RecordDefinition();
						// TODO
						// record.setRecordData(r);
						records.getRecord().add(record);
					});
					return responseFactory.createSearchRetrieveResponse(resp);
				});
	}

	protected Uni<JAXBElement<SearchRetrieveResponseDefinition>> emptyResult(Query<?> query) {
		return Uni.createFrom().item(super.createResponse()).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}
}
