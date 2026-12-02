# Building

You can use the Docker images from Docker.IO. If you want to build the
service yourself, for whatever reason, follow the steps below:

1. Build the native executable, which will be under
   `/target/*-runner`. This takes up to 10 Minutes!

```shell
./mvnw clean package -Dnative
```

2. Put the native executable into a Micro Linux Image, i.e., a
distro-less image, i.e. a Linux without package manager, without
systemd, just stripped out everything not required to drive a service
in a kubernetes pod.

```shell

```

3. Run the containerized service:

```shell
docker run -p 8080:8080 --mount type=bind,src=$(realpath sru-record.xml),dst=/work/sru-record.xml -it scdh/fcs-endpoint
```

Successful start should look like this:

```__  ____  __  _____   ___  __ ____  ______
 --/ __ \/ / / / _ | / _ \/ //_/ / / / __/
 -/ /_/ / /_/ / __ |/ , _/ ,< / /_/ /\ \
--\___\_\____/_/ |_/_/|_/_/|_|\____/___/
2026-12-02 18:12:36,910 INFO  [de.ulbms.scdh.search.sru.XmlSRUExplainRecord] (main) read SRU explain record from sru-record.xml. Done
2026-12-02 18:12:36,911 INFO  [io.quarkus] (main) search-endpoint 0.0.1-SNAPSHOT native (powered by Quarkus 4.0.1) started in 0.027s. Listening on: http://0.0.0.0:8080
2026-12-02 18:12:36,911 INFO  [io.quarkus] (main) Profile prod activated. 
2026-12-02 18:12:36,911 INFO  [io.quarkus] (main) Installed features: [cache, cdi, reactive-mysql-client, rest, rest-jackson, rest-jaxb, smallrye-context-propagation, vertx]

```

4. Check out the service!

explain:

```shell
curl curl 'http://localhost:8080/'
```

health:

```shell
curl 'http://localhost:8080/health/backends'
```

## For use with SQL

Support for SQL is a build-time property. Each connection to a SQL
database is initiated at build-time; there's no way to add a
connection at run-time, but it can be configured (host, port, user,
auth, database, etc.) at runtime.

The project offers a pre-build docker images with a single connection
to a RDBMS. The container images are tagged accordingly, e.g.,
`:mariadb` for a connection to MariaDB.

If you want more than a single SQL backend, you will have to add
connections to a properties file and re-build the service, so backends
connections are instantiated at build-time.

1. build native executable with mariadb profile

```shell
./mvnw -Dnative-mariadb package
```

2. build docker image

```shell
docker build -f src/main/docker/Dockerfile.native-micro -t scdh/fcs-endpoint:mariadb .
```
