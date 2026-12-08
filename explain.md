# Explain Record

An FCS endpoint must provide a so called explain record, which plays
an important role in client auto-configuration. It provides
machine-readable information about its own features and setup, but
also metadata to be presented to humans in aggregators. 

In the Aggregating FCS endpoint, there is an XML file, which is once
loaded at start time, which has the whole XML fragment, which is part
of a SRU explain response. The file has to be provided at a certain
location: `sru-record.xml` in the current working directory. In a
docker service image, it is:

```
/work/sru-record.xml
```

There is an example [`explain.xml`](examples/explain.xml) file, that
you can take as a starting point. After putting your institution
etc. in there, provide it to the service by mounting it into the
container image:

```shell
docker run \
       --mount type=bind,src=/path/to/MY-EXPLAIN.xml,dst=/work/sru-record.xml \
	   ...
```

Note, that the `src` path has to be an absolute path. You can use
[`realpath`](realpath) to make absolute paths from relative paths.

```shell
docker run \
       --mount type=bind,src=$(realpath MY-EXPLAIN.xml),dst=/work/sru-record.xml \
	   ...
```

## Configuration Options

The structure and content of the explain record is determined in the [SRU specification](). 

You can also have a look into the XML schema definition, located at
`src/main/xsd/explain.xsd`, which is also a source for documentation.
