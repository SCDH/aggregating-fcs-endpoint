# Aggregating FCS Endpoint

[![Tests](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/test.yaml/badge.svg)](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/test.yaml)
[![Formatting](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/formatting.yaml/badge.svg)](https://github.com/SCDH/aggregating-fcs-endpoint/actions/workflows/formatting.yaml)

**State**: 🚧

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


- static or dynamic endpoint description (explain operation) or combination of both
  - static: made from an XML file that is once read at startup and that
    lists all (top-level) resources searchable through the endpoint.
  - dynamic: make the list of (top-level) resources from a dynamic
    backend, e.g., the search engine with a special search query.
- Solr as backend
  - search over multiple collections and/or multiple Solr services is
    collected into single FCS response
- support for other backends with low code effort
- Capabilities
  - Basic Search (CQL conformance level 2) and Hits dataview
  - Advanced Search and Advanced dataview (planned)


**Docs**: will come

## Getting started

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not a _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build a _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as a _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/search-endpoint-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.


## Details

### Q&A

#### Why another implementation?

More and simpler configuration is required.

#### Why is this not based on the Clarin reference implementation?

In fact, this package has dependencies on Clarin's `sru-server` and `fcs-simple-endpoint`. But, yes, only some basic
constants are used. Correct, yes, this implementation does not take on Servlets. –– This leads to the point: The
project at hand uses Quarkus, a modern supersonic Java framework, that combines modern development features with current
deployment requirements: We can ship a tiny distro-less docker container optimized for deployment on kubernets,
consisting of not more than a linux kernel and the service compiled to a native executable: no JVM, no Servlet-container.
Say: We minimize the attack surface. Moreover: Quarkus is built around a reactive core, with non-blocking, async
processing, and writing managed beans brings a nice declaritive style and unprecedented extensiblilty.

And, ey, there are more awesome resources than these Servlet reference packages. Clarin and SRU also provide XML Schema
Definitions, that allowed us to offload tons of development burden on.  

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
typesafety to constructing XML, and inherently serializes to valid XML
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
