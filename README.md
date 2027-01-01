# Hotel Booking & Operations System (OSGi version)

WIF3006 Component-Based Software Engineering, Group 2. This is the OSGi version of our Spring Boot system. It is based on [HotelBookingApp](https://github.com/kayaalpkoker/HotelBookingApp) (MIT License).

It runs on Apache Karaf 4.4.14, which uses Apache Felix as its OSGi framework.

## Set up once

You need JDK 17 and MySQL 8. Run all commands from the folder of this repository.

1. Use JDK 17 in every terminal where you build or start Karaf. On macOS:

   ```sh
   export JAVA_HOME=$(/usr/libexec/java_home -v 17)
   ```

2. Download Karaf and unpack it into the folder `karaf` (ignored by Git). On Windows, use the [.zip file](https://archive.apache.org/dist/karaf/4.4.14/apache-karaf-4.4.14.zip).

   ```sh
   mkdir -p karaf
   curl -L https://archive.apache.org/dist/karaf/4.4.14/apache-karaf-4.4.14.tar.gz | tar xz -C karaf
   ```

3. Create the database `hotel_booking_osgi` and its user. The example is for MySQL in a Docker container named `hotel-mysql`.

   ```sh
   docker exec -i hotel-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < database/create-database.sql
   ```

## Build and run

```sh
./mvnw install
karaf/apache-karaf-4.4.14/bin/karaf clean
```

`clean` removes the bundles of the last run. Then type in the Karaf console:

```
feature:repo-add mvn:hotelbooking/hotelbooking.features/1.0.0-SNAPSHOT/xml/features
feature:install hotelbooking-rooms
rooms:numbers DOUBLE 3
```

Stop the implementation and start it again. The commands of the client disappear and come back:

```
bundle:stop hotelbooking.rooms.impl
scr:list
bundle:start hotelbooking.rooms.impl
```

Leave Karaf with `shutdown -f`.

| Feature | What it installs |
|---|---|
| `hotelbooking-rooms` | Interface, implementation and client bundles |
| `hotelbooking-rooms-test` | The same, and the test driver bundle. It prints its results in the console |
| `hotelbooking-database` | Hibernate, transactions and the connection to MySQL |
| `hotelbooking-storagetest` | The storage test. It compares two ways to save data. Cases 6 and 8 each fail for one of them |

## Bundles

Each folder `hotelbooking.*` is one bundle. `MANIFEST.MF` and `component.xml` are written by hand, in `src/main/resources/META-INF`.

| Bundle | Contents |
|---|---|
| `hotelbooking.model` | Classes shared by all bundles |
| `hotelbooking.rooms.ifce` | Interface only |
| `hotelbooking.rooms.impl` | Implementation. Exports no package |
| `hotelbooking.rooms.client` | Shell commands. Knows only the interface |
| `hotelbooking.rooms.test` | Test driver |

If you use a class from another bundle, add its package to `Import-Package`. Maven does not notice a missing one: it shows up only when the bundle runs in Karaf.
