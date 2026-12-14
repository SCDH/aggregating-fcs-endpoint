# Aggregating FCS Endpoint

[![Tests](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/test.yaml/badge.svg)](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/test.yaml)
[![Formatting](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/formatting.yaml/badge.svg)](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/formatting.yaml)
[![docker.io](https://img.shields.io/docker/v/scdh/aggregating-fcs-endpoint?label=docker.io)](https://hub.docker.com/r/scdh/aggregating-fcs-endpoint/)
[![pulls](https://img.shields.io/docker/pulls/scdh/aggregating-fcs-endpoint)](https://hub.docker.com/r/scdh/aggregating-fcs-endpoint/)

This is an endpoint implementation for [Clarin / Text+ Federated
Content
Search](https://clarin-eric.github.io/fcs-misc/fcs-core-2-specs/fcs-core-2.html),
FCS.

It is designed as a broker that translates and passes an FCS query to
various search backends and collects their responses, transforms them
to the required XML response and sends the response back to the
wire. The endpoint is suitable for adding multiple top-level resources
(e.g. editions, collections or other projects) to the FCS
infrastructure.

The internals: The project uses modern Java frameworks like
[Quarkus](https://quarkus.io/) and
[Mutiny](https://smallrye.io/smallrye-mutiny/latest/) for a reactive
service that fires requests against backends in parallel and
processing the responses asynchronously and in parallel.


- capabilities
  - Basic Search (CQL conformance level 2) and Hits data view
  - Advanced Search and Advanced data view (planned)
- dynamic endpoint description (explain operation)
  - make the list of (top-level and nested) resources from backend
    data, e.g., the search engine with a special search query.
- backends
  - search over multiple backends is collected into single FCS response
  - Apache Solr
	- search over multiple collections and/or multiple Solr services
  - RDMBS
	- search over multiple instances and/or databases
	- support for MySQL, MariaDB, PostgreSQL, mssql, DB2, Oracle
  - ElasticSearch: planned

### Implementation State

-  [![progress milestone 1](https://img.shields.io/github/milestones/progress-percent/scdh/aggregating-fcs-endpoint/1)](https://github.com/SCDH/aggregating-fcs-endpoint/milestone/1)
-  [![progress milestone 2](https://img.shields.io/github/milestones/progress-percent/scdh/aggregating-fcs-endpoint/2)](https://github.com/SCDH/aggregating-fcs-endpoint/milestone/2)

## Getting started

The recommend way to get an Aggregating FCS Endpoint up and running is to use our container images from [DockerHub](https://hub.docker.com/r/scdh/aggregating-fcs-endpoint/).

```shell
docker pull scdh/aggregating-fcs-endpoint
```

The [documentation](doc) describes how to configure backends and which
specific image to use for your needs.

To run the service at let it listen to port 80 on localhost, do:

```shell
docker run \
	   --mount type=bind,src=/PATH/TO/MY_CONFIG.properties:/work/config/application.properties \
	   --mount type=bind,src=/PATH/TO/MY_EXPLAIN.xml,dst=/work/sru-record.xml \
	   -i --rm -p 80:8080 \
	   scdh/aggregating-fcs-endpoint
```

Thus, 2 configuration files are required:

- a properties file containing general service configuration and
  configuration entries for all the connected backends, which is
  mounted to `/work/config/application.properties` inside the
  container
- an XML file containing the endpoint's explain record, which must be
  mounted to `/work/sru-record.xml`.
  
Read the [docs](doc) to find out about these files and more details
about running the image.

An SRU 2.0 compliant endpoint must provide an explain record at its
[base URL](https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part3-sru2.0/searchRetrieve-v1.0-os-part3-sru2.0.html#_Toc324162431):

```shell
curl 'http://localhost/?x-fcs-endpoint-description=true'
```

Everything else unfolds from the information provided in the `zr:serverInfo`, i.e., the search operation is under the
path given in the [database property](https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part3-sru2.0/searchRetrieve-v1.0-os-part3-sru2.0.html#_Toc324162424),
see also [SRU conformance](https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part7-explain/searchRetrieve-v1.0-os-part7-explain.html#_Toc313548553),
and [FCS, chapter 3](https://office.clarin.eu/v/CE-2026-2664-fcs-v22.pdf).

```shell
curl 'http://localhost/fcs?query=barbara'
```

The `/fcs` path supports all parameters as described in the FCS specs.

## Details

### Q&A

#### Why another implementation?

More and simpler configuration is required.

#### Why is this not based on the Clarin reference implementation?

In fact, this package has dependencies on Clarin's `sru-server` and `fcs-simple-endpoint`. But, yes, only some basic
constants are used. Correct, yes, this implementation does not take on Servlets. –– This leads to the point: The
project at hand uses Quarkus, a modern supersonic Java framework, that combines modern development features with current
deployment requirements: We can ship a tiny distro-less docker container optimized for deployment on Kubernetes,
consisting of not more than a Linux kernel and the service compiled to a native executable: no JVM, no Servlet-container.
Say: We minimize the attack surface. Moreover: Quarkus is built around a reactive core, with non-blocking, async
processing, and writing managed beans brings a nice declarative style and unprecedented extensibility.


#### How to attach another type search backend, say, ES?

At minimum, you need to implement
[`SearchRetrieveAdapter`](https://zivgitlab.uni-muenster.de/SCDH/search-technologies/search-endpoint/-/blob/main/src/main/java/de/ulbms/scdh/search/sru/adapter/SearchRetrieveAdapter.java?ref_type=heads)
and make it an `@ApplicationScoped` bean. Quarkus' bean container will
then [automatically inject](https://quarkus.io/guides/cdi/) it into
the Java bean for the `SearchRetrieve` operation. Do not try to
instantiate it there; but let the bean manager do the work for you.


#### Where is class X?

If you wonder, where classes like `SearchRetrieveResponseDefinition`,
`RecordDefinition` or `DataViewType` are defined: This project
generates more than 100 Java classes form XML Schema Definitions
(XSD), that SRU and Clarin provide. The generated classes are not
checked into version control. If you want to read them, you have to
build the project and then have a look under
`target/generated-sources/jaxb/`. Also have a look into the [API
docs](https://scdh.zivgitlabpages.uni-muenster.de/search-technologies/search-endpoint/)
where they are all documented.

#### What about streaming?

The service is built around Quarkus and Mutiny, which have strong
support for streaming. The code makes already use of
[Multi-Pipelines](https://quarkus.io/guides/mutiny-primer/#reactive-streams),
so from architecture everything is in place for streaming result
batches from the search backends as soon as their response is there.

However, there is currently a barrier, that lies in XML. To make use
of SRU and Clarin resources, XML serialization is based on
[JAXB](https://en.wikipedia.org/wiki/Jakarta_XML_Binding)
classes compiled from SRU's and Clarin's [XSDs](src/main/xsd). This
allowed to not bother about well-formedness and triangles and all the
stuff. But the JAXB marshaler can only emit well-formed documents, no
cuts.

So, yes, this project feels like supersonic-modern and oldish slow at
the same time. But, XCJ/JAXB definitively speeds up dev time, extends
type safety to constructing XML, and inherently serializes to valid XML
responses. Which is: Nice!

There is also the hurdle of diagnostics collection.


## External Resources

### XSD

This project uses XJC for generating JAXB classes from the hilarious
XML Schema Definitions from the infrastructure providers: 

- XSD for SRU components has been copied from
  https://www.loc.gov/standards/sru/sru-2-0.html
- XSD for FCS components has been copied from
  https://github.com/clarin-eric/fcs-misc/tree/main/fcs-core-2/attachments

Copies are in `src/main/xsd`.

### Reference Implementation

Learned a lot from Erik Körner's [endpoint reference
implementation](https://github.com/clarin-eric/awesome-fcs#reference-implementations-for-sru--fcs)
and the [LexFCS Solr
endpoint](https://github.com/saw-leipzig/lexfcs-endpoint).


### Related Guides

- REST Jackson
  ([guide](https://quarkus.io/guides/rest#json-serialisation)):
  Jackson serialization support for Quarkus REST. This extension is
  not compatible with the quarkus-resteasy extension, or any of the
  extensions that depend on it
