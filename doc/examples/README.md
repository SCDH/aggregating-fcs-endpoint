# Examples

This directory shows example configurations.

## `mariadb.properties`

A config for using the MariaDB/MySQL dev service started on `./mvnw
quarkus:dev` but from the container image:

```shell
docker run \
	   -v $(realpath doc/examples/mariadb.properties):/work/config/application.properties \
	   --mount type=bind,src=$(realpath sru-record.xml),dst=/work/sru-record.xml \
	   --add-host=host.docker.internal:host-gateway \
	   -i --rm -p 4080:8080 \
	   scdh/aggregating-fcs-endpoint:mariadb
```

The config contains the line `quarkus.datasource.reactive.url =
mariadb://host.docker.internal:32793/quarkus`. You will have to change
the port, to make it run for your setup. You get the actual port from the output of `docker ps`:

```shell
$ docker ps
CONTAINER ID   IMAGE                        COMMAND                  CREATED          STATUS          PORTS                                                                      NAMES
0a2d9e29e4c3   mariadb:12.3                 "docker-entrypoint.s…"   12 minutes ago   Up 12 minutes   0.0.0.0:32793->3306/tcp, :::32793->3306/tcp                                recursing_nightingale
30405453009e   testcontainers/ryuk:0.14.0   "/bin/ryuk"              12 minutes ago   Up 12 minutes   0.0.0.0:32792->8080/tcp, :::32792->8080/tcp                                testcontainers-ryuk-7af232bb-4ca1-4a3b-929e-7f4c85c3125f
...
```

Watch out for the internal port of the mariadb container: 32793 in this case.

Instead of editing the file, you can also override the config property
with an environmewnt variable:

```shell
docker run \
	   -v $(realpath doc/examples/mariadb.properties):/work/config/application.properties \
	   --mount type=bind,src=$(realpath sru-record.xml),dst=/work/sru-record.xml \
	   --add-host=host.docker.internal:host-gateway \
	   --env QUARKUS_DATASOURCE_REACTIVE_URL="mariadb://host.docker.internal:32793/quarkus" \
	   -i --rm -p 4080:8080 \
	   scdh/aggregating-fcs-endpoint:mariadb
```

## `mariadb.env`

Instead of using a properties file, you can also pass an env file to docker:


```shell
docker run \
	   --env-file $(realpath doc/examples/mariadb.env) \
	   --mount type=bind,src=$(realpath sru-record.xml),dst=/work/sru-record.xml \
	   --add-host=host.docker.internal:host-gateway \
	   --env QUARKUS_DATASOURCE_REACTIVE_URL="mariadb://host.docker.internal:32793/quarkus" \
	   -i --rm -p 4080:8080 \
	   scdh/aggregating-fcs-endpoint:mariadb
```

This sets exactly the same configuration options as mounting
`mariadb.properties` as shown above.
