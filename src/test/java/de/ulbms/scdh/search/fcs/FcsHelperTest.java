package de.ulbms.scdh.search.fcs;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;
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
}
