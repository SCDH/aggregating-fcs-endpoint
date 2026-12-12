package de.ulbms.scdh.search.fcs;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.fcs.operations.Explain;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class FcsHelperTest {

	@Mock
	UriInfo uriInfo;

	@Mock
	Explain explainOperation;

	@InjectMocks
	FcsHelper fcsHelper;

	@Test
	void testHasFcsContextWithoutQueryParams() {
		when(uriInfo.getQueryParameters()).thenReturn(new MultivaluedHashMap<>());
		assertFalse(fcsHelper.hasFcsContext());
		assertEquals(List.of(), fcsHelper.getFcsContext());
	}

	@Test
	void testHasFcsContextWithFcsContext() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		assertTrue(fcsHelper.hasFcsContext());
		assertEquals(List.of("resource1"), fcsHelper.getFcsContext());
	}

	@Test
	void testHasFcsContextWithNullFcsContext() {
		// edge case
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", null);
		when(uriInfo.getQueryParameters()).thenReturn(params);
		assertFalse(fcsHelper.hasFcsContext());
		assertEquals(List.of(), fcsHelper.getFcsContext());
	}

	@Disabled
	@Test
	void testHasFcsContextWithEmptyFcsContext() {
		// edge case
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		assertFalse(fcsHelper.hasFcsContext());
		assertEquals(List.of(), fcsHelper.getFcsContext());
	}

	@Test
	void testHasFcsContextWithFcsContextMultiple() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1, resource2 , resource3");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		assertTrue(fcsHelper.hasFcsContext());
		assertEquals(3, fcsHelper.getFcsContext().size());
		assertTrue(fcsHelper.getFcsContext().containsAll(List.of("resource1", "resource2", "resource3")));
	}

	@Test
	void testMultipleFcsContextWithFcsContextMultiple() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1, resource2");
		params.add("x-fcs-context", "resource1, resource3");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		assertTrue(fcsHelper.hasFcsContext());
		assertEquals(3, fcsHelper.getFcsContext().size());
		assertTrue(fcsHelper.getFcsContext().containsAll(List.of("resource1", "resource2", "resource3")));
	}

	ResourceBackendMapping BACKEND_MAP = new ResourceBackendMapping(
			Map.of("resource1", "b1", "resource2", "b2", "resource3", "b1"), Map.of(), Map.of(), List.of(), Map.of());

	@Test
	void testGetBackendsRequiredForContext() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		when(explainOperation.getBackendMap()).thenReturn(Uni.createFrom().item(BACKEND_MAP));
		AtomicReference<Uni<Set<String>>> backends = new AtomicReference<>();
		assertDoesNotThrow(() -> backends.set(fcsHelper.getBackendsRequiredForContext()));
		var uni = backends.get();
		assertInstanceOf(Uni.class, uni);
		UniAssertSubscriber<Set<String>> subscriber =
				fcsHelper.getBackendsRequiredForContext().subscribe().withSubscriber(UniAssertSubscriber.create());
		subscriber.awaitItem().assertItem(Set.of("b1")).assertCompleted();
	}

	@Test
	void testGetBackendsRequiredForContextMultiple() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1,resource2");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		when(explainOperation.getBackendMap()).thenReturn(Uni.createFrom().item(BACKEND_MAP));
		AtomicReference<Uni<Set<String>>> backends = new AtomicReference<>();
		assertDoesNotThrow(() -> backends.set(fcsHelper.getBackendsRequiredForContext()));
		var uni = backends.get();
		assertInstanceOf(Uni.class, uni);
		UniAssertSubscriber<Set<String>> subscriber =
				fcsHelper.getBackendsRequiredForContext().subscribe().withSubscriber(UniAssertSubscriber.create());
		subscriber.awaitItem().assertItem(Set.of("b1", "b2")).assertCompleted();
	}

	@Test
	void testGetBackendsRequiredForContextMultipleToSame() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1,resource3");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		when(explainOperation.getBackendMap()).thenReturn(Uni.createFrom().item(BACKEND_MAP));
		AtomicReference<Uni<Set<String>>> backends = new AtomicReference<>();
		assertDoesNotThrow(() -> backends.set(fcsHelper.getBackendsRequiredForContext()));
		var uni = backends.get();
		assertInstanceOf(Uni.class, uni);
		UniAssertSubscriber<Set<String>> subscriber =
				fcsHelper.getBackendsRequiredForContext().subscribe().withSubscriber(UniAssertSubscriber.create());
		subscriber.awaitItem().assertItem(Set.of("b1")).assertCompleted();
	}

	@Test
	void testGetBackendsRequiredForContextUnknown() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "unknown");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		when(explainOperation.getBackendMap()).thenReturn(Uni.createFrom().item(BACKEND_MAP));
		AtomicReference<Uni<Set<String>>> backends = new AtomicReference<>();
		assertDoesNotThrow(() -> backends.set(fcsHelper.getBackendsRequiredForContext()));
		var uni = backends.get();
		assertInstanceOf(Uni.class, uni);
		UniAssertSubscriber<Set<String>> subscriber =
				fcsHelper.getBackendsRequiredForContext().subscribe().withSubscriber(UniAssertSubscriber.create());
		subscriber.awaitItem().assertItem(Set.of()).assertCompleted();
	}

	@Test
	void testGetBackendsRequiredForContextKnownAndUnknown() {
		MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
		params.add("x-fcs-context", "resource1,unknown");
		when(uriInfo.getQueryParameters()).thenReturn(params);
		when(explainOperation.getBackendMap()).thenReturn(Uni.createFrom().item(BACKEND_MAP));
		AtomicReference<Uni<Set<String>>> backends = new AtomicReference<>();
		assertDoesNotThrow(() -> backends.set(fcsHelper.getBackendsRequiredForContext()));
		var uni = backends.get();
		assertInstanceOf(Uni.class, uni);
		UniAssertSubscriber<Set<String>> subscriber =
				fcsHelper.getBackendsRequiredForContext().subscribe().withSubscriber(UniAssertSubscriber.create());
		subscriber.awaitItem().assertItem(Set.of("b1")).assertCompleted();
	}
}
