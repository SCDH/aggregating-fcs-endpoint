package de.ulbms.scdh.search.sru.config;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "server")
public interface Server {

	String host();

	int port();

	int sslPort();

	String database();
}
