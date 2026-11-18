package de.ulbms.scdh.search.sru;

public class SRUException extends RuntimeException {

	private final int code;

	public SRUException(String message, int code) {
		super(message);
		this.code = code;
	}

	public int getCode() {
		return code;
	}
}
