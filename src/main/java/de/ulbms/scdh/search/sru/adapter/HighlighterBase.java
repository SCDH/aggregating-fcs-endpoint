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

	final Pattern wordDelim;

	protected HighlighterBase(Configuration config) {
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
	public T highlight(String text, Query<?> query) {
		return highlight(text, query, config.searchRetrieve());
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public T highlight(String text, Query<?> query, Configuration.SearchRetrieveFragmentFormat localConfig) {
		T result = mkResult();
		Configuration.SearchRetrieveFragmentFormat format;
		if (localConfig == null) {
			format = config.searchRetrieve();
		} else {
			format = localConfig;
		}
		var queue = new Queue(format.wordsBeforeMatch());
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
					addText(result, w);
				}
				// write highlighted term to sb
				addHighlighted(result, word);
				addText(result, matcher.group()); // add delimiter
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
				addText(result, word);
				addText(result, matcher.group());
			}
			lastEnd = matcher.end();
		}
		if (matchSeen) {
			return result;
		} else if (wordsCount > 0) {
			// return incipit, i.e. start of text
			addText(result, text.substring(0, incipitEnd));
			return result;
		} else {
			// fallback when tokenization regex does not match text
			addText(result, text.substring(0, Math.min(text.length(), format.maxCharacters())));
			return result;
		}
	}

	/**
	 * Creates the data structure to be returned. It must be able to take side effects made by
	 * {@link #addText(Object, String)} and {@link #addHighlighted(Object, String)}.
	 */
	protected abstract T mkResult();

	/**
	 * Adds text to the result.<p/>
	 *
	 * To make implementations thread-safe, the result structured is passed into this method and must be changed by
	 * side effect.
	 *
	 * @param result - the result, which is changed as a side effect of this method call.
	 * @param s - the text to add
	 */
	protected abstract void addText(T result, String s);

	/**
	 * Adds highlighted text to the result.<p/>
	 *
	 * To make implementations thread-safe, the result structured is passed into this method and must be changed by
	 * side effect.
	 *
	 * @param result - the result, which is changed as a side effect of this method call.
	 * @param s - the text to highlight and add
	 */
	protected abstract void addHighlighted(T result, String s);
}
