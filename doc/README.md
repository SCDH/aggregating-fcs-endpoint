# Configuring the Aggregating FCS Endpoint

## Explain Configuration

- [explain](explain.md) explains how provide XML for the endpoints
  explain response.

## Backend Configuration

- [Solr](solr.md) for connecting to Apache Solr search engines
- [RDBMS](RDBMS.md) for connecting to relational database backends

### Secrets

Putting passwords or other authentication secrets into a configuration
file is a bad idea. Please note, that all configuration options
described in the backend guides can also be passed into the container
as environment variables. So, use this technique to pass secrets to
the container:

```shell
 export SECRET=s3cr3t ## maybe set by secret manager

docker run \
      --mount type=bind,src=/path/to/MY.properties,dst=/work/config/application.properties \
      --mount type=bind,src=/path/to/MY-EXPLAIN.xml,dst=/work/sru-record.xml \
      -i --rm -p 80:8080 \
      --env QUARKUS_DATASOURCE_PASSWORD=$SECRET
      scdh/aggregating-fcs-endpoint
```

 

## Configuration Examples

See the [`examples`](examples) directory!

## Development Guide

The [**Dev Guide**](dev.md) is the right starting point, if you want
to get involved with the code.
