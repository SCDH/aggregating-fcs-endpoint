# Relational Databases as Backends

The *Aggregating FCS Endpoint* supports SQL backends, a single one or
multiple ones, even from different types of RDBMSs.

There are pre-built container images on
[DockerHub](https://hub.docker.com/r/scdh/aggregating-fcs-endpoint)
which can connect to a single RDBMS. The images are tagged
accordingly, e.g., `:mariadb` for a connection to MariaDB. You will
have to re-build the service, if you want the endpoint to connect to
more than one RDBMS. Details are described below.

## Configuring a Single Backend

### Connection Properties

Properties for connecting to a database are defined by Quarkus. Please
have a look into the [Quarkus documentation for
data sources](https://quarkus.io/guides/datasource/).

Here's only an example configuration:

```
quarkus.datasource.reactive.url = postgresql:///swift-db
quarkus.datasource.reactive.max-size = 20
quarkus.datasource.username=swifty
quarkus.datasource.password=...
```

Note, that this defines the so-called `default` datasource (as opposed
to named data sources). Its name is `default`, and each property name
is equivalent to `quarkus.datasource."default".reactive.url =...`
etc. This is only mentioned because the further configuration takes
this (hidden) name.


### Endpoint Properties

#### Search Retrieve

Let's start with an example SQL section of a `application.properties`
file:

```
# SQL section


sql.backends."default".basic-search.column = text
sql.backends."default".basic-search.select = pid, concat(ref, '/', fragments.id) as ref, language, text
sql.backends."default".basic-search.table = fragments LEFT JOIN resources ON fragments.resources_id = resources.id
sql.backends."default".record-search.column = text
sql.backends."default".record-search.select = *
sql.backends."default".record-search.table = resources
```

All SQL-related properties are prefixed `sql.`, and all
backend-related properties are prefixed `sql.backend."NAME".`.

Hereinafter, the most important properties are described.  The
definitive and always up-to-date description of SQL-related properties
is at the [`SqlConfigMapping`
API-docs](https://scdh.zivgitlabpages.uni-muenster.de/search-technologies/search-endpoint/de/ulbms/scdh/search/sru/adapter/sql/SqlConfigMapping.html).

##### Query Building

Properties related to building a SQL query from CQL (Clarin FCS basic
search): 

(Property names are without prefix; e.g. `basic-search.column` will be
`sql.backend."NAME".basic-search.column` in a properties file.)



| property name             | required | default | example                                                                  | description                                                                                                                                      |
|:--------------------------|:---------|:--------|--------------------------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------|
| `basic-search.column`     | y        |         | `text`                                                                   | column name in WHERE clause, which is constructed by the query builder from CQL                                                                  |
| `basic-search.select`     | y        |         | `pid, concat(ref, '/', fragments.id) as ref, language, text`             | vector of columns SELECTed, optionally with AS aliases                                                                                           |
| `basic-search.table`      | y        |         | `fragments LEFT JOIN resources ON fragments.resources_id = resources.id` | table name or JOIN expression defining the source relation of the data                                                                           |
| `basic-search.cte`        | n        |         |                                                                          | optional CTE in front of SELECT                                                                                                                  |
| `basic-search.pid-column` | n        | `pid`   | `pid`                                                                    | column name with persistent record identifiers used in addendum for constraining search to certain resources with `WHERE pid IN (x-fcs-context)` |

Here is the schema, how these configuration properties are used to build a SQL query:

```
[basic-search.cte] SELECT basic-search.select FROM basic-search.table WHERE { CQL-transformation(basic-search.column) } [AND basic-search.pid-column IN ($x-fcs-context)] LIMIT $maximumRecords OFFSET $startRecord
```

Total number of matches is just similar:

```
[basic-search.cte] SELECT count(*) as  WHERE { CQL-transformation(basic-search.column) } [AND basic-search.pid-column IN ($x-fcs-context)]
```

Please note, that the optional `basic-search.cte` makes this extremely
expressive as it gives you the power of CTEs.

The WHERE clause takes the translated CQL query. Currently, search is
in one column, i.e., `basic-search.column`, which meets FCS'
constraint on CQL perfectly, which excludes fields.


##### Data View

The Properties for the Hits data view define, how the table resulting
from the query is translated to the FCS XML format. There is a strong
interconnection of the column vector defined by `basic-search.select`
with these properties. It is important to know, that access to column
data is by column **name**, not index. So, consider using `AS` in
`basic-search.select` for naming columns!



| property         | required | default | example | description                                                        |
|:-----------------|:---------|:--------|---------|:-------------------------------------------------------------------|
| `hits-spec.pid`  | n        | `pid`   | `pid`   | name of the column containing the resources PID                    |
| `hits-spec.ref`  | n        | `ref`   | `ref`   | name of the column containing the URI of the resource              |
| `hits-spec.text` | n        | `text`  | `text`  | name of the column containing the text of the resource of fragment |

Observe, how the column names of the example match the column names
listed in the above example for `basic-search.select`.

The length of the fragment text can be controlled by
`sql.backends."NAME".result-max-length`, which defaults to 250
characters.

#### Explain

Since the endpoint description is dynamically generated from backend
data, there are a similar configuration options for the explain
operation.

##### Query Building


##### Endpoint Description


## Testing

During testing a configuration, it helps a lot to know what's going
on. Therefore, make the endpoint's logging more verbose by putting a
line into the `application.properties` file:


```
quarkus.log.category."de.ulbms.scdh".level = debug
```

This make debug messages show up containing, e.g., the SQL queries
build from the CQL queries run on the search retrieve operation.

Example message for searchRetrieve:

```
2026-12-02 22:02:48,944 DEBUG [de.ulbms.scdh.search.sru.adapter.sql.SqlSearchRetrieveAdapter] (vert.x-eventloop-thread-0) SQL for count query in default datasource: SELECT COUNT(*) FROM fragments LEFT JOIN resources ON fragments.resources_id = resources.id WHERE text LIKE '%class%' ESCAPE '\\';
2026-12-02 22:02:48,945 DEBUG [de.ulbms.scdh.search.sru.adapter.sql.SqlSearchRetrieveAdapter] (vert.x-eventloop-thread-0) SQL for record query in default datasource: SELECT pid, concat(ref, '/', fragments.id) as ref, language, text FROM fragments LEFT JOIN resources ON fragments.resources_id = resources.id WHERE text LIKE '%class%' ESCAPE '\\' LIMIT 100 OFFSET 0 ;
2026-12-02 22:02:48,968 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlHits] (vert.x-eventloop-thread-0) transforming 3 rows from SQL
2026-12-02 22:02:48,969 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlHits] (vert.x-eventloop-thread-0) row: [example-resource-1,https://example.com/resources/1/1,eng,Is there a text in this class?]
2026-12-02 22:02:48,969 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlHits] (vert.x-eventloop-thread-0) row: [example-resource-1,https://example.com/resources/1/2,eng,Is there a fish in this class?]
2026-12-02 22:02:48,969 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlHits] (vert.x-eventloop-thread-0) row: [example-resource-2,https://example.com/resources/2/5,eng,Functions are first class citizens.]
```


Example message for explain:

(Note, that the result of the explain operation is cached, so
repeatedly curling it, won't result in debug messages. You need to
restart or clear the cache by hitting `/health/backends/invalidate`!)

```
2026-12-02 21:58:10,913 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlEndpointDescription] (vert.x-eventloop-thread-1) getting endpoint descriptions from 1 SQL backends
2026-12-02 21:58:10,914 DEBUG [de.ulbms.scdh.search.fcs.adapter.sql.SqlEndpointDescription] (vert.x-eventloop-thread-1) SQL for record query in default datasource: SELECT * FROM resources
```



## Multiple Backends

Support for SQL is a build-time property! Each connection to a SQL
database is [instantiated at
build-time](https://quarkus.io/guides/datasource/); there's no way to
add a connection at run-time.  But it can be configured (pool size,
host, port, user, auth, database, etc.) at runtime, i.e. without
re-building. Why? It's a feature of
[Quarkus](https://quarkus.io/guides/datasource/) and the GraalVM
compiler, that moves initialization from runtime (startup) to build
time and in this way provides optimizations and integrates configured
data sources with Quarkus features such as security, health checks, and
metrics.

If you want the service to connect to more than a single SQL backend,
you will have to add connections to a properties file and re-build the
service, for backends connections are initialized at build-time.

You should have a look into the following chapters of the Quarkus
documentation:

- Configure Data Source: https://quarkus.io/guides/datasource/

Note, that this project uses the *reactive* variants of the backend clients.

You do not have to provide the full configuration for the backends at
build time. But each backend has be listed by name and the RDBMS type
has to be provided:

In `application.properties` (see
`src/main/resources/application.properties`) include each database
backend:

```
quarkus.datasource."swift".db-kind=postgresql
quarkus.datasource."obi-wan".db-kind=berkley
quarkus.datasource."dio".db-kind=mariadb
quarkus.datasource."schlonz".db-kind=mariadb
```

These `*.db-kind` properties result in built-time initialization of
different connections. These can then be configured at service startup
(runtime).

Then [rebuild](build.md) the docker image.

When starting the container image, further configuration can be passed
in an `application.properties` file by mounting it into the container
image.

The details of the configuration properties are the same as for the
[single backend](#configuring-a-single-backend). The only difference
is that the properties are required once per backend:

Connection configuration under `quarkus.datasource."NAME".*` and
endpoint configuration under `sql.backends."NAME".*`:


```
# Connection configuration for each Quarkus datasource

quarkus.datasource."swift".reactive.url = postgresql:///swift-db
quarkus.datasource."swift".reactive.max-size = 20
quarkus.datasource."swift".username=swifty
quarkus.datasource."swift".password=...
quarkus.datasource."swift"....

quarkus.datasource."obi-van".reactive.url = berkley:///the-cabine
...

# Endpoint configuration for each SQL datasource

sql.backends."swift".basic-search.column = text
sql.backends."swift".basic-search.select = pid, concat(ref, '/', fragments.id) as ref, language, text
sql.backends."swift".basic-search.table = fragments LEFT JOIN resources ON fragments.resources_id = resources.id
sql.backends."swift".record-search.column = text
sql.backends."swift".record-search.select = *
sql.backends."swift".record-search.table = resources

sql.backends."obi-van".basic-search.column = lescript
...

```



