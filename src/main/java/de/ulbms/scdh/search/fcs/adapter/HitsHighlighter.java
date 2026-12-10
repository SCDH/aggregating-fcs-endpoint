package de.ulbms.scdh.search.fcs.adapter;

import de.ulbms.scdh.search.fcs.model.hits.ObjectFactory;
import de.ulbms.scdh.search.fcs.model.hits.Result;
import de.ulbms.scdh.search.sru.Configuration;
import de.ulbms.scdh.search.sru.adapter.HighlighterBase;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * A {@link de.ulbms.scdh.search.sru.adapter.Highlighter} implementation for the Hits data view.
 */
@Singleton
public class HitsHighlighter extends HighlighterBase<Result> {

	private final ObjectFactory objectFactory = new ObjectFactory();

	@Inject
	public HitsHighlighter(Configuration config) {
		super(config);
	}

	@Override
	protected Result mkResult() {
		return new Result();
	}

	@Override
	protected void addText(Result result, String s) {
		result.getContent().add(s);
	}

	@Override
	protected void addHighlighted(Result result, String s) {
		var hit = objectFactory.createResultHit(s);
		result.getContent().add(hit);
	}
}
