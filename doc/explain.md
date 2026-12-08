# The SRU Explain Record

Have a look at [`doc/examples/explain.xml`](examples/explain.xml). You can take it as it is for tests. For production, 
change at the description and institution information.

## Server Info

The content of the `<zr:serverInfo>` element will be reset by the service, for consistency reasons. However, in the
application.properties, it is required to set the following properties, which will be propagated to `<zr:serverInfo>`:

```
server.host = localhost
server.port = 8080
server.ssl-port = 8443
```

## SRU Specification

For a full documentation of the explain record, consult the
[SRU specification](https://docs.oasis-open.org/search-ws/searchRetrieve/v1.0/os/part7-explain/searchRetrieve-v1.0-os-part7-explain.html)
or the [XML Schema Definition](../src/main/xsd/explain.xsd) for it.