package de.ulbms.scdh.search.fcs.operations;

import de.ulbms.scdh.search.fcs.database.SearchRetrieveProvider;
import de.ulbms.scdh.search.fcs.model.resource.ResourceType;
import de.ulbms.scdh.search.sru.model.response.ObjectFactory;
import de.ulbms.scdh.search.sru.model.response.RecordDefinition;
import de.ulbms.scdh.search.sru.model.response.RecordsDefinition;
import de.ulbms.scdh.search.sru.model.response.SearchRetrieveResponseDefinition;
import de.ulbms.scdh.search.sru.query.CQLQueryParser;
import de.ulbms.scdh.search.sru.query.Query;
import io.quarkus.arc.All;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.xml.bind.JAXBElement;
import java.util.List;
import java.util.stream.Stream;
import org.jboss.logging.Logger;

@RequestScoped
public class SearchRetrieve extends de.ulbms.scdh.search.sru.operations.SearchRetrieve<ResourceType> {

	private static final Logger LOG = Logger.getLogger(SearchRetrieve.class);

	@Inject
	@All
	List<SearchRetrieveProvider> searchRetrieveProviders;

	public Uni<JAXBElement<SearchRetrieveResponseDefinition>> searchCollect(
			String rawQuery, String queryType, String version, int startRecord, int maximumRecords) {

		Query<?> query = parse(queryType, version, rawQuery);

		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
			return Multi.createFrom()
					.iterable(searchRetrieveProviders)
					.onItem()
					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
					.collect()
					.asList()
					.map(batches -> paginate(batches, startRecord, maximumRecords))
					.map(paginated -> toXml(paginated, cqlQuery));
		} else {
			LOG.debugf("query type %s requested", queryType);
			return emptyResult(query);
		}
	}

	//	public Multi<List<JAXBElement<RecordDefinition>>> streamBatches(
	//			String rawQuery, String queryType, String version, int startRecord, int maximumRecords) {
	//
	//		Query<?> query = parse(queryType, version, rawQuery);
	//
	//		if (query instanceof CQLQueryParser.CQLQuery cqlQuery) {
	//			return Multi.createFrom()
	//					.iterable(searchRetrieveProviders)
	//					.onItem()
	//					.transformToMultiAndMerge(provider -> provider.asyncBasicSearch(cqlQuery))
	//					.map(resources -> {
	//						return batchToXml(resources)
	//								.map(responseFactory::createRecord)
	//								.toList();
	//					});
	//		} else {
	//			LOG.debugf("query type %s requested", queryType);
	//			return Uni.createFrom()
	//					.item(List.of(responseFactory.createRecord(new RecordDefinition())))
	//					.toMulti();
	//		}
	//	}

	protected JAXBElement<SearchRetrieveResponseDefinition> toXml(PaginatedSruResult rs, Query<?> query) {
		SearchRetrieveResponseDefinition resp = super.createResponse();
		resp.setEchoedSearchRetrieveRequest(query.echo());
		RecordsDefinition records = new RecordsDefinition();
		resp.setRecords(records);
		records.getRecord().addAll(batchToXml(rs).toList());
		return responseFactory.createSearchRetrieveResponse(resp);
	}

	ObjectFactory responseFactory = new ObjectFactory();

	protected Stream<RecordDefinition> batchToXml(PaginatedSruResult rs) {
		return rs.getRecords().stream().map(r -> {
			RecordDefinition record = new RecordDefinition();
			// TODO
			// record.setRecordData(r);
			return record;
		});
	}

	protected Uni<JAXBElement<SearchRetrieveResponseDefinition>> emptyResult(Query<?> query) {
		return Uni.createFrom().item(super.createResponse()).map(r -> {
			r.setEchoedSearchRetrieveRequest(query.echo());
			return responseFactory.createSearchRetrieveResponse(r);
		});
	}
}
