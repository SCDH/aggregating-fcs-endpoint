# Dev Guide

This **Dev Guide** is the right starting point, if you want to get
involved with the code or want to build the artifacts from the code.

## Compiling

```shell script
./mvnw compile
```

## Testing

```shell script
./mvnw verify
```

This runs the whole test suite include integration tests. For unit tests only, run `./mvnw test`.

There's a special target for running tests continuously during
development, which is very convenient:

```shell script
./mvnw quarkus:test
```

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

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

### Build profiles

If you want to connect an RDBMS as backend, you'll need to select a
backend-specific build profile for creating the native executable:

E.g. for MariaDB, run:

```shell script
./mvnw package -Dnative-mariadb
```

## Supporting further backend types

### Supporting further RDBMS

For adding support for further types of relational databases, these steps have to be taken:

1. Add build profile in `pom.xml`. Watch out for the `native-mariadb`
   build profile and a new profile for the desired DB
   support. There's a list of Java packages that provide connectivity
   in the [Quarkus
   docs](https://quarkus.io/guides/databases-dev-services/). It's
   important to choose the reactive variant,
   `quarkus-reactive-*-client`.
   
2. Add the build profile to the list of build profiles in the CI/CD pipeline in `.gitlab-ci.yml`:
   ```yaml
     .profiles: &profiles
       parallel:
         matrix:
           - PROFILE: [ "native", "native-mariadb", "[PROFILE_NAME]" ]
   ```

## SQL-Adapter Development

When creating SQL Adapters, be it for query builders or data views, it
is recommended to use a [Quarkus Dev
Service](https://quarkus.io/guides/dev-services/), i.e. layer that
provides almost effortless setup of containerized services for
development and testing.

In dev mode (`./mvnw quarkus:dev`) a container with MySQL/MariaDB is spinned up. A sample database is created on populated by evaluating `src/main/resources/sql/tables.sql`.

### Connect with other client

1. Find port mysql is listening to:

```shell
$ docker ps
CONTAINER ID   IMAGE                        COMMAND                  CREATED          STATUS          PORTS                                         NAMES
18c4e6ea1668   mariadb:12.3                 "docker-entrypoint.s…"   16 minutes ago   Up 16 minutes   0.0.0.0:32824->3306/tcp, :::32824->3306/tcp   musing_poincare
2ebb864c47f1   testcontainers/ryuk:0.14.0   "/bin/ryuk"              16 minutes ago   Up 16 minutes   0.0.0.0:32823->8080/tcp, :::32823->8080/tcp   testcontainers-ryuk-4e5ceebe-7f7e-486e-b83d-27f1794137d0
```

⇒ **32824** is the port!

2. Use mysql command line client to connect:

```shell
$ mysql --host localhost --port 32824 --user quarkus --password quarkus
Enter password: 
Reading table information for completion of table and column names
You can turn off this feature to get a quicker startup with -A
 
Welcome to the MariaDB monitor.  Commands end with ; or \g.
Your MariaDB connection id is 6
Server version: 12.3.3-MariaDB-ubu2404 mariadb.org binary distribution
 
Copyright (c) 2000, 2018, Oracle, MariaDB Corporation Ab and others.
 
Type 'help;' or '\h' for help. Type '\c' to clear the current input statement.
 
MariaDB [quarkus]> show databases;
+--------------------+
| Database           |
+--------------------+
| information_schema |
| quarkus            |
+--------------------+
2 rows in set (0.001 sec)
 
MariaDB [quarkus]> use quarkus
Database changed
MariaDB [quarkus]> show tables;
+-------------------+
| Tables_in_quarkus |
+-------------------+
| fragments         |
| resources         |
+-------------------+
2 rows in set (0.001 sec)
 
MariaDB [quarkus]> select * from fragments;
+----+--------------+----------+--------------------------------+
| id | resources_id | language | text                           |
+----+--------------+----------+--------------------------------+
|  1 |            1 | eng      | Is there a text in this class? |
|  2 |            1 | eng      | Is there a fish in this class? |
|  3 |            1 | eng      | Where is Stanley?              |
|  4 |            1 | deu      | Findet Nemo!                   |
+----+--------------+----------+--------------------------------+
4 rows in set (0.001 sec)
 
MariaDB [quarkus]> select * from resources;
+----+--------------------+---------------------------------+--------------------+---------------------------+-------------------+--------+
| id | pid                | landing_page_uri                | title              | description               | institution       | parent |
+----+--------------------+---------------------------------+--------------------+---------------------------+-------------------+--------+
|  1 | example-resource-1 | https://example.com/resources/1 | The Thing          | example thingery          | library of things |   NULL |
|  2 | example-resource-2 | https://example.com/resources/2 | The Next Thing     | the cause of backpressure | library of things |   NULL |
|  3 | example-resource-3 | https://example.com/resources/3 | The Next Big Thing | too big to pass easy      | library of things |      2 |
+----+--------------------+---------------------------------+--------------------+---------------------------+-------------------+--------+
3 rows in set (0.001 sec)
```


2026-12-01 21:55:40,662 ERROR [io.quarkus.resteasy.reactive.jackson.runtime.mappers.NativeInvalidDefinitionExceptionMapper] (executor-thread-1) tools.jackson.databind.exc.InvalidDefinitionException: No serializer found for class de.ulbms.scdh.search.sru.a--
