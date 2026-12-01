package de.ulbms.scdh.search.sru.adapter;

import java.util.List;

/**
 * A {@link BackendRegistry} is a registry of configured clients for a certain type of backend.
 *
 * @param <T> - the type of backend client
 * @param <C> - the type of configuration the client
 * @param <B> - a {@link Backend} record encapsulating backend client and config
 */
public interface BackendRegistry<T, C, B extends Backend<T, C>> {

	/**
	 * Returns a list of all configured backends of this type {@link T}.
	 */
	List<B> getAll();

	/**
	 * Returns a {@link Backend} record wrapping a configured client by its name.
	 * @param name - the name of the backend (instance, not type)
	 * @return - a record wrapping all relevant information
	 */
	B get(String name);
}
