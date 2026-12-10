package de.ulbms.scdh.search.sru.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.TestBase;
import de.ulbms.scdh.search.sru.query.Query;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class HighlighterTest extends TestBase {

	@Mock
	Query<?> query;

	Highlighter<?> highlighter;

	@BeforeEach
	public void setup() {
		Configuration config = createTestSruConfig(Map.of("search-retrieve.search-retrieve.max-characters", "50"));
		highlighter = new HighlighterBase<String>(config) {

			@Override
			public String highlightToXml(String text, Query<?> query) {
				return "";
			}

			@Override
			public String highlightToXml(
					String text, Query<?> query, Configuration.SearchRetrieveFragmentFormat localConfig) {
				return "";
			}
		};
	}

	@Test
	public void testSimpleTerm() {
		when(query.terms()).thenReturn(List.of("hello"));
		String match = "Say hello, Laus!";
		assertEquals("Say <hits:Hit>hello</hits:Hit>, Laus!", highlighter.highlight(match, query));
	}

	@Test
	public void testNoMatch() {
		when(query.terms()).thenReturn(List.of());
		String match = "A horse is a horse is a horse of course! Gib gummi!";
		assertEquals(
				"A horse is a horse is a horse of",
				highlighter.highlight(match, query).strip());
	}

	@Test
	public void testNoMatchSingleWord() {
		// when(query.terms()).thenReturn(List.of());
		String text = "Hello";
		assertEquals("Hello", highlighter.highlight(text, query));
	}

	@Test
	public void testNoMatchSingleBigWord() {
		// when(query.terms()).thenReturn(List.of());
		String text =
				"Donaudampfschifffahrtsgesellschaftskapitänsdiplomstudiengangsordnungsreiswolfzahnbrüstengriffholzlackausdüstungstermokoeffizientspezifikationsausfertigung";
		assertEquals("Donaudampfschifffahrtsgesellschaftskapitänsdiploms", highlighter.highlight(text, query));
	}
}
