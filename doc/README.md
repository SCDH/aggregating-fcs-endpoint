# Configuring the Aggregating FCS Endpoint

Two configuration files are required:

- an XML file containing the endpoint's explain record
- a properties file containing (or alternatively `.env` file)
  providing
  - backend configuration
  - general service configuration like host info, authentication, etc.


## Explain Record

- [explain](explain.md) explains how provide XML for the endpoints
  explain response.

## Properties File

### Backend Configuration

- [Solr](solr.md) for connecting to Apache Solr search engines
- [RDBMS](RDBMS.md) for connecting to relational database backends

#### Secrets

Putting passwords or other authentication secrets into a configuration
file is a bad idea. Please note, that all configuration options
described in the backend guides can also be passed into the container
as environment variables. So, use this technique to pass secrets to
the container:

```shell
 export SECRET=s3cr3t ## maybe set by secret manager

docker run \
      --mount type=bind,src=/path/to/CONFIG.properties,dst=/work/config/application.properties \
      --mount type=bind,src=/path/to/EXPLAIN.xml,dst=/work/sru-record.xml \
      -i --rm -p 80:8080 \
      --env QUARKUS_DATASOURCE_PASSWORD=$SECRET
      scdh/aggregating-fcs-endpoint
```

### `.env` Files

Instead of in an `application.properties` file, config options can
also be provided in `.env` files.

Using `.env` files (as well as single environment variables) requires
to rewrite property names. Details are documented in an other
[doc](https://smallrye.io/smallrye-config/Main/config/environment-variables/),
but this can serve as a general rule:

- letters are transformed to uppercase
- non-letter characters are replaces with `_`

Thus, e.g., `sql.backends."default".basic-search.column` becomes
`SQL_BACKENDS__DEFAULT__BASIC_SEARCH_COLUMN`.

The `.env` file is passed into the container using `--env-file`:

```shell
docker run \
	   --env-file /path/to/CONFIG.env \
	   --mount type=bind,src=/path/to/EXPLAIN.xml,dst=/work/sru-record.xml \
	   -i --rm -p 4080:8080 \
	   scdh/aggregating-fcs-endpoint
```

### Authentication

You can set up authentication for the endpoints by simply adding the
required properties to `application.properties`. Follow the [Quarkus
guide to
authentication](https://quarkus.io/guides/security-authentication-mechanisms/)!

### SSL

TODO

## Configuration Examples

See the [`examples`](examples) directory!

## Development Guide

The [**Dev Guide**](dev.md) is the right starting point, if you want
to get involved with the code.
