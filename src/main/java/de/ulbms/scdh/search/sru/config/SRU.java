package de.ulbms.scdh.search.sru.config;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "sru")
public interface SRU {

	String version();

	String recordSchema();
}
