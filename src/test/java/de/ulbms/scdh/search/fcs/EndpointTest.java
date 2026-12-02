package de.ulbms.scdh.search.fcs;

import static de.ulbms.scdh.search.fcs.ServerInfoProvider.SERVER_DATABASE;
import static org.junit.jupiter.api.Assertions.*;

import de.ulbms.scdh.search.fcs.model.endpoint.EndpointDescription;
import de.ulbms.scdh.search.sru.model.explain.Explain;
import de.ulbms.scdh.search.sru.model.response.*;
import eu.clarin.sru.server.SRUConstants;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.xml.bind.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.math.BigInteger;
import java.net.URL;
import java.util.List;
import org.junit.jupiter.api.Test;

@TestHTTPEndpoint(Endpoint.class)
@QuarkusTest
public class EndpointTest {

	@Inject
	JAXBContext jaxbContext;

	/**
	 * Helper method that returns a record as a string for convenient testing of content.
	 */
	private String getHitString(RecordDefinition record) throws JAXBException {
		Marshaller marshaller = jaxbContext.createMarshaller();
		StringWriter sw = new StringWriter();
		ObjectFactory sruResponseFactory = new ObjectFactory();
		marshaller.marshal(sruResponseFactory.createRecord(record), sw);
		return sw.toString();
	}

	private List<Explain> getExplainRecord(ExplainResponseDefinition xml) {
		return xml.getRecord().getRecordData().getContent().stream()
				.filter(c -> c instanceof Explain)
				.map(x -> (Explain) x)
				.toList();
	}

	// explain

	@TestHTTPResource("/")
	URL baseUrl;

	@Test
	public void testExplainAtBaseUrl() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = baseUrl.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNull(xml.getDiagnostics(), "has diagnostic");
				assertNotNull(xml.getRecord().getRecordData());
				assertFalse(getExplainRecord(xml).isEmpty());
				assertEquals(
						SERVER_DATABASE,
						getExplainRecord(xml)
								.getFirst()
								.getServerInfo()
								.getDatabase()
								.getValue());
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getHost(), "host info present");
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getPort(), "port info present");
				assertNull(
						xml.getExtraResponseData(), "no endpoint description without x-fcs-endpoint-description=true");
			} else {
				assertEquals(1, 2, "not an explain record at base URL");
			}
		}
	}

	@TestHTTPResource("?x-fcs-endpoint-description=true")
	URL baseUrlXFcsEndpointDescription;

	@Test
	public void testExplainAtBaseUrlXFcsEndpointDescription() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = baseUrlXFcsEndpointDescription.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNull(xml.getDiagnostics(), "has diagnostic");
				assertNotNull(xml.getRecord().getRecordData());
				assertFalse(getExplainRecord(xml).isEmpty());
				assertEquals(
						SERVER_DATABASE,
						getExplainRecord(xml)
								.getFirst()
								.getServerInfo()
								.getDatabase()
								.getValue());
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getHost(), "host info present");
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getPort(), "port info present");
				assertNotNull(xml.getExtraResponseData());
				assertInstanceOf(
						EndpointDescription.class,
						xml.getExtraResponseData().getAny().getFirst(),
						"ed:EndpointDescription present!");
			} else {
				assertEquals(1, 2, "not an explain record at base URL");
			}
		}
	}

	@Test
	public void testExplainAtPath() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explain.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNull(xml.getDiagnostics(), "has diagnostic");
				assertNotNull(xml.getRecord().getRecordData());
				assertFalse(getExplainRecord(xml).isEmpty());
				assertEquals(
						SERVER_DATABASE,
						getExplainRecord(xml)
								.getFirst()
								.getServerInfo()
								.getDatabase()
								.getValue());
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getHost(), "host info present");
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getPort(), "port info present");
				assertNull(
						xml.getExtraResponseData(), "no endpoint description without x-fcs-endpoint-description=true");
			} else {
				assertEquals(1, 2, "not an explain record at base URL");
			}
		}
	}

	@TestHTTPResource("?x-fcs-endpoint-description=true")
	URL explainXFcsEndpointDescription;

	@Test
	public void testExplainXFcsEndpointDescription() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explainXFcsEndpointDescription.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNull(xml.getDiagnostics(), "has diagnostic");
				assertNotNull(xml.getRecord().getRecordData());
				assertFalse(getExplainRecord(xml).isEmpty());
				assertEquals(
						SERVER_DATABASE,
						getExplainRecord(xml)
								.getFirst()
								.getServerInfo()
								.getDatabase()
								.getValue());
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getHost(), "host info present");
				assertNotNull(getExplainRecord(xml).getFirst().getServerInfo().getPort(), "port info present");
				assertNotNull(xml.getExtraResponseData());
				assertInstanceOf(
						EndpointDescription.class,
						xml.getExtraResponseData().getAny().getFirst(),
						"ed:EndpointDescription present!");
			} else {
				assertEquals(1, 2, "not an explain record at base URL");
			}
		}
	}

	// searchRetrieve

	@TestHTTPResource("/fcs?query=class")
	URL pathWithQueryClass;

	@Test
	public void testQueryParameterOnly() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = pathWithQueryClass.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertEquals(3, xml.getRecords().getRecord().size(), "3 records");
				for (int i = 0; i < 3; i++) {
					assertEquals(
							BigInteger.valueOf(i + 1),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 1");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("text"),
						"record order is deterministic, first record about texts");
			}
		}
	}

	@TestHTTPResource("/fcs")
	URL pathOnly;

	@Test
	public void testPathOnly() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = pathOnly.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertNull(xml.getRecords(), "no records");
				assertNotNull(xml.getDiagnostics(), "has diags");
			}
		}
	}


	// query: record pagination

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class")
	URL searchRetrieveWithClass;

	@Test
	public void testPagingWithClass() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClass.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertEquals(3, xml.getRecords().getRecord().size(), "3 records");
				for (int i = 0; i < 3; i++) {
					assertEquals(
							BigInteger.valueOf(i + 1),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 1");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("text"),
						"record order is deterministic, first record about texts");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=2")
	URL searchRetrieveWithClassStartRecord2;

	@Test
	public void testPagingWithClassStartRecord2() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord2.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertEquals(2, xml.getRecords().getRecord().size(), "2 records");
				for (int i = 0; i < 2; i++) {
					assertEquals(
							BigInteger.valueOf(i + 2),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 2");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("fish"),
						"record order is deterministic, first record about fish");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=3")
	URL searchRetrieveWithClassStartRecord3;

	@Test
	public void testPagingWithClassStartRecord3() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord3.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertEquals(1, xml.getRecords().getRecord().size(), "1 record");
				for (int i = 0; i < 1; i++) {
					assertEquals(
							BigInteger.valueOf(i + 3),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 3");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("Functions"),
						"record order is deterministic, first record about Functions");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=2&maximumRecords=1")
	URL searchRetrieveWithClassStartRecord2MaximumRecords1;

	@Test
	public void testPagingWithClassStartRecord2MaximumRecords1() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord2MaximumRecords1.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertEquals(BigInteger.valueOf(3), xml.getNextRecordPosition());
				assertEquals(1, xml.getRecords().getRecord().size(), "1 record");
				for (int i = 0; i < 1; i++) {
					assertEquals(
							BigInteger.valueOf(i + 2),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 2");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("fish"),
						"record order is deterministic, first record about fish");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=3&maximumRecords=1")
	URL searchRetrieveWithClassStartRecord3MaximumRecords1;

	@Test
	public void testPagingWithClassStartRecord3MaximumRecords1() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord3MaximumRecords1.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition());
				assertEquals(1, xml.getRecords().getRecord().size(), "1 record");
				for (int i = 0; i < 1; i++) {
					assertEquals(
							BigInteger.valueOf(i + 3),
							xml.getRecords().getRecord().get(i).getRecordPosition(),
							"position of record, starting from 2");
				}
				assertTrue(
						getHitString(xml.getRecords().getRecord().getFirst()).contains("Functions"),
						"record order is deterministic, first record about Functions");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&maximumRecords=0")
	URL searchRetrieveWithClassMaximumRecords0;

	@Test
	public void testPagingWithClassMaximumRecords0() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassMaximumRecords0.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				// just the total number of matches, but not records
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record. Is this correct?");
				assertEquals(0, xml.getRecords().getRecord().size(), "no records");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&maximumRecords=-10")
	URL searchRetrieveWithClassMaximumRecordsNegative;

	@Test
	public void testPagingWithClassMaximumRecordsNegative() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassMaximumRecordsNegative.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				// just the total number of matches, but not records
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record. Is this correct?");
				assertEquals(0, xml.getRecords().getRecord().size(), "no records");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=-10")
	URL searchRetrieveWithClassStartRecordNegative;

	@Test
	public void testPagingWithClassStartRecordNegative() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecordNegative.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertNull(xml.getRecords(), "no records");
				assertNotNull(xml.getDiagnostics(), "has diagnostics");
				assertEquals(1, xml.getDiagnostics().getDiagnostic().size());
				assertEquals(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE,
						xml.getDiagnostics().getDiagnostic().getFirst().getUri());
				assertEquals(
						"startRecord",
						xml.getDiagnostics().getDiagnostic().getFirst().getDetails());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=0")
	URL searchRetrieveWithClassStartRecord0;

	@Test
	public void testPagingWithClassStartRecord0() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord0.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertNull(xml.getRecords(), "no records");
				assertNotNull(xml.getDiagnostics(), "has diagnostics");
				assertEquals(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE,
						xml.getDiagnostics().getDiagnostic().getFirst().getUri());
				assertEquals(
						"startRecord",
						xml.getDiagnostics().getDiagnostic().getFirst().getDetails());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&queryType=cql&query=class&startRecord=40")
	URL searchRetrieveWithClassStartRecord40;

	@Test
	public void testPagingWithClassStartRecordExceeds() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClassStartRecord40.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals(BigInteger.valueOf(3), xml.getNumberOfRecords());
				assertNull(xml.getNextRecordPosition(), "no next record");
				assertTrue(
						xml.getRecords() == null || xml.getRecords().getRecord().isEmpty(), "no records");
				assertNotNull(xml.getDiagnostics(), "has diagnostics");
				assertEquals(
						SRUConstants.SRU_FIRST_RECORD_POSITION_OUT_OF_RANGE,
						xml.getDiagnostics().getDiagnostic().getFirst().getUri());
			}
		}
	}

	// ?version=

	@Test
	public void textSearchRetrieveDefaultVersion() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieveWithClass.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=1.2")
	URL searchRetrieve12;

	@Test
	public void testSearchRetrieveVersion12() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve12.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("1.2", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=2.0")
	URL searchRetrieve20;

	@Test
	public void textSearchRetrieveVersion20() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve20.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=explain&version=3.0")
	URL searchRetrieve30;

	@Test
	public void testSearchRetrieveVersion30() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve30.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNotNull(xml.getDiagnostics(), "has diagnostic");
			}
		}
	}

	@TestHTTPResource("/fcs?operation=explain")
	URL explain;

	@Test
	public void textExplainDefaultVersion() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explain.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=explain&version=1.2")
	URL explainVersion12;

	@Test
	public void textExplainVersion12() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explainVersion12.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("1.2", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=explain&version=2.0")
	URL explainVersion20;

	@Test
	public void textExplainVersion20() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explainVersion20.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=explain&version=3.0")
	URL explainVersion30;

	@Test
	public void textExplainVersion30() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = explainVersion30.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof ExplainResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNotNull(xml.getDiagnostics(), "has diagnostic");
			}
		}
	}

	// ?queryType=

	@Test
	public void testSearchRetrieveQueryTypeVersion12DefaultCql() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve12.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("1.2", xml.getVersion());
				assertEquals("cql", xml.getEchoedSearchRetrieveRequest().getQueryType());
				assertEquals(3, xml.getRecords().getRecord().size(), "3 records");
				assertNull(xml.getDiagnostics());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=1.2&queryType=cql")
	URL searchRetrieve12WithQueryTypeParameter;

	@Test
	public void testSearchRetrieveQueryTypeVersion12WithParameter() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve12WithQueryTypeParameter.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("1.2", xml.getVersion());
				assertNull(xml.getEchoedSearchRetrieveRequest());
				assertTrue(
						xml.getRecords() == null || xml.getRecords().getRecord().isEmpty(), "0 records");
				assertNotNull(xml.getDiagnostics());
				assertEquals(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER,
						xml.getDiagnostics().getDiagnostic().getFirst().getUri());
				assertEquals(
						"queryType",
						xml.getDiagnostics().getDiagnostic().getFirst().getDetails());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=2.0")
	URL searchRetrieve20WithClass;

	@Test
	public void testSearchRetrieveQueryTypeVersion20DefaultCql() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve20WithClass.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertEquals("cql", xml.getEchoedSearchRetrieveRequest().getQueryType());
				assertEquals(3, xml.getRecords().getRecord().size(), "3 records");
				assertNull(xml.getDiagnostics());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=2.0&queryType=cql")
	URL searchRetrieve20WithQueryTypeParameter;

	@Test
	public void testSearchRetrieveQueryTypeVersion20WithParameter() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve20WithQueryTypeParameter.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertEquals("cql", xml.getEchoedSearchRetrieveRequest().getQueryType());
				assertEquals(3, xml.getRecords().getRecord().size(), "3 records");
				assertNull(xml.getDiagnostics());
			}
		}
	}

	@TestHTTPResource("/fcs?operation=searchRetrieve&query=class&version=2.0&queryType=unknown")
	URL searchRetrieve20WithQueryTypeUnknown;

	@Test
	public void testSearchRetrieve20WithQueryTypeUnknown() throws IOException, JAXBException {
		Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
		try (InputStream in = searchRetrieve20WithQueryTypeUnknown.openStream()) {
			JAXBElement<?> response = (JAXBElement<?>) unmarshaller.unmarshal(in);
			if (response.getValue() instanceof SearchRetrieveResponseDefinition xml) {
				assertEquals("2.0", xml.getVersion());
				assertNull(xml.getEchoedSearchRetrieveRequest());
				assertTrue(
						xml.getRecords() == null || xml.getRecords().getRecord().isEmpty(), "0 records");
				assertNotNull(xml.getDiagnostics());
				assertEquals(
						SRUConstants.SRU_UNSUPPORTED_PARAMETER_VALUE,
						xml.getDiagnostics().getDiagnostic().getFirst().getUri());
				assertEquals(
						"queryType",
						xml.getDiagnostics().getDiagnostic().getFirst().getDetails());
			}
		}
	}
}
