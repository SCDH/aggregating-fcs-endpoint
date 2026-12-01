package de.ulbms.scdh.search.sru.adapter;

/**
 * Backends, of whatever type, have some common structure, that is represented by this interface. Its method names
 * conform the record syntax, so records can easily implement this interface.
 *
 * @param <T> - The client type.
 * @param <C> - The type of configuration for the client.
 */
public interface Backend<T, C> {

	/**
	 * Returns the backend client.
	 */
	T backend();

	/**
	 * Returns the configuration.
	 */
	C config();

	/**
	 * The name of the background.
	 */
	String name();

	/**
	 * Returns the type of the backend.
	 */
	String type();
}
