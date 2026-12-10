package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.query.Query;
import java.util.LinkedList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A base class for {@link Highlighter}s offering highlighting capability for text output.
 */
public abstract class HighlighterBase<T> implements Highlighter<T> {

	public static final String WORD_DELIMITER = "[\\s\\p{P}]+";

	final Configuration config;

	protected Pattern wordDelim;

	public HighlighterBase(Configuration config) {
		this.config = config;
		wordDelim = Pattern.compile(WORD_DELIMITER);
	}

	private static class Queue extends LinkedList<String> {

		final int capacity;

		private Queue(int capacity) {
			super();
			this.capacity = capacity;
		}

		@Override
		public boolean add(String s) {
			if (size() >= capacity) super.removeFirst();
			return super.add(s);
		}
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String highlight(String text, Query<?> query) {
		return highlight(text, query, config.searchRetrieve());
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String highlight(String text, Query<?> query, Configuration.SearchRetrieveFragmentFormat localConfig) {
		Configuration.SearchRetrieveFragmentFormat format;
		if (localConfig == null) {
			format = config.searchRetrieve();
		} else {
			format = localConfig;
		}
		var queue = new Queue(format.wordsBeforeMatch());
		StringBuilder hl = new StringBuilder(); // accumulator for highlighted output
		boolean matchSeen = false;
		int wordsAfter = format.wordsAfterMatch();
		Matcher matcher = wordDelim.matcher(text);
		int lastEnd = 0;
		int wordsCount = 0;
		// incipit is a fallback output, when no query term is found in text: it is the start of the text
		int incipitMaxLength = format.wordsBeforeMatch() + format.wordsAfterMatch();
		int incipitEnd = 0;
		while (matcher.find()) {
			wordsCount++;
			String word = text.substring(lastEnd, matcher.start());
			if (!matchSeen && query.terms().stream().anyMatch(word::contains)) {
				matchSeen = true;
				// write queue to sb
				for (String w : queue) {
					hl.append(w);
				}
				// write highlighted term to sb
				hl.append(format.highlightingPre());
				hl.append(word);
				hl.append(format.highlightingPost());
				hl.append(matcher.group()); // add delimiter
			} else if (!matchSeen) {
				// add word and delimiter to queue
				queue.add(text.substring(lastEnd, matcher.end()));
				if (wordsCount < incipitMaxLength) {
					incipitEnd = matcher.end();
				}
			} else if (wordsAfter == 0) {
				// there's been enough post-term words; done
				break;
			} else {
				// add post-term word
				wordsAfter--;
				hl.append(word);
				hl.append(matcher.group());
			}
			lastEnd = matcher.end();
		}
		if (matchSeen) {
			return hl.toString();
		} else if (wordsCount > 0) {
			// return incipit, i.e. start of text
			return text.substring(0, incipitEnd);
		} else {
			// fallback when tokenization regex does not match text
			return text.substring(0, Math.min(text.length(), format.maxCharacters()));
		}
	}
}
