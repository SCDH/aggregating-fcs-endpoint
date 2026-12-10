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

	HighlighterBase<?> highlighter;

	@BeforeEach
	public void setup() {
		Configuration config = createTestSruConfig(Map.of("search-retrieve.search-retrieve.max-characters", "50"));
		highlighter = new HighlighterBase<StringBuilder>(config) {

			@Override
			protected StringBuilder mkResult() {
				return new StringBuilder();
			}

			@Override
			protected void addText(StringBuilder result, String s) {
				result.append(s);
			}

			@Override
			protected void addHighlighted(StringBuilder result, String s) {
				result.append("<hits:Hit>").append(s).append("</hits:Hit>");
			}
		};
	}

	@Test
	public void testSimpleTerm() {
		when(query.terms()).thenReturn(List.of("hello"));
		String match = "Say hello, Laus!";
		assertEquals(
				"Say <hits:Hit>hello</hits:Hit>, Laus!",
				highlighter.highlight(match, query).toString());
	}

	@Test
	public void testNoMatch() {
		when(query.terms()).thenReturn(List.of());
		String match = "A horse is a horse is a horse of course! Gib gummi!";
		assertEquals(
				"A horse is a horse is a horse of",
				highlighter.highlight(match, query).toString().strip());
	}

	@Test
	public void testNoMatchSingleWord() {
		// when(query.terms()).thenReturn(List.of());
		String text = "Hello";
		assertEquals("Hello", highlighter.highlight(text, query).toString());
	}

	@Test
	public void testNoMatchSingleBigWord() {
		// when(query.terms()).thenReturn(List.of());
		String text =
				"Donaudampfschifffahrtsgesellschaftskapitänsdiplomstudiengangsordnungsreiswolfzahnbrüstengriffholzlackausdüstungstermokoeffizientspezifikationsausfertigung";
		assertEquals(
				"Donaudampfschifffahrtsgesellschaftskapitänsdiploms",
				highlighter.highlight(text, query).toString());
	}
}
