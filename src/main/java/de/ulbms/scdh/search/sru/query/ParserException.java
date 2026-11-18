package de.ulbms.scdh.search.sru.query;

import de.ulbms.scdh.search.sru.SRUException;

public class ParserException extends SRUException {
	public ParserException(String message) {
		super(message, 10);
	}
}
