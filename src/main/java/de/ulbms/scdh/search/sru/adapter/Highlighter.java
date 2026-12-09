package de.ulbms.scdh.search.sru.adapter;

import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.query.Query;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.LinkedList;

@ApplicationScoped
public class Highlighter {

	final Configuration config;

	public Highlighter(Configuration config) {
		this.config = config;
	}

	public String highlight(String match, Query<?> query) {
		var queue = new LinkedList<String>() {
			final int capacity = config.searchRetrieve().wordsBeforeMatch();

			@Override
			public boolean add(String s) {
				if (size() >= capacity) super.removeFirst();
				return super.add(s);
			}
		};
		StringBuilder sb = new StringBuilder();
		boolean matchSeen = false;
		int wordsAfter = config.searchRetrieve().wordsAfterMatch();
		for (String word : match.split("\\s+")) {
			if (!matchSeen && query.terms().contains(word)) {
				matchSeen = true;
				for (String w : queue) {
					sb.append(w);
					sb.append(" ");
				}
				sb.append(config.searchRetrieve().highlightingPre());
				sb.append(word);
				sb.append(config.searchRetrieve().highlightingPost());
			} else if (!matchSeen) {
				queue.add(word);
			} else if (wordsAfter == 0) {
				break;
			} else {
				wordsAfter--;
				sb.append(" ");
				sb.append(word);
			}
		}
		if (!matchSeen) {
			for (String w : queue) {
				sb.append(w);
				sb.append(" ");
			}
		}
		return sb.toString();
	}
}
