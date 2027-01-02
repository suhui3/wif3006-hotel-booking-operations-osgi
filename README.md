# Hotel Booking & Operations System (OSGi version)

WIF3006 Component-Based Software Engineering, Group 2. This is the OSGi version of our Spring Boot system. It is based on [HotelBookingApp](https://github.com/kayaalpkoker/HotelBookingApp) (MIT License).

It runs on Apache Karaf 4.4.14, which uses Apache Felix as its OSGi framework.

## Set up once

You need JDK 17 and MySQL 8, and MySQL must be running whenever you start Karaf. Run all commands from the folder of this repository.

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
feature:install hotelbooking-demodata
```

The first start creates the tables and the demo data. Now log in and try a command:

```
hotel:login manager2@hotel.com 1
rooms:hotels
rooms:availability 7
rooms:quote 7 2027-03-19 2027-03-22 DOUBLE:2
```

Each pricing rule is a bundle of its own. Stop the weekend rule and ask for the same price again: it is lower. Start the rule, and the old price is back:

```
bundle:stop hotelbooking.rule.weekend
rooms:quote 7 2027-03-19 2027-03-22 DOUBLE:2
bundle:start hotelbooking.rule.weekend
rooms:quote 7 2027-03-19 2027-03-22 DOUBLE:2
```

Stop an implementation and start it again. The commands of its client disappear and come back:

```
bundle:stop hotelbooking.rooms.impl
scr:list
bundle:start hotelbooking.rooms.impl
```

Leave Karaf with `shutdown -f`.

### Commands

`rooms:hotels` shows the ID of each hotel. The examples use hotel 7, the Camel Boutique Hotel Berlin of `manager2@hotel.com`. Put a value with spaces in quotes.

| Use case | What it does | Who | Example |
|---|---|---|---|
| | Log in, log out, show who is logged in | Everyone | `hotel:login manager2@hotel.com 1`<br>`hotel:logout`<br>`hotel:whoami` |
| | List the hotels. An admin sees all, a manager their own | Manager, admin | `rooms:hotels` |
| | Show one hotel | Manager, admin | `rooms:hotel 7` |
| | Add a hotel. Each room type is `type:rooms:price` | Manager | `rooms:addHotel "Hotel Example" "Main Street 1" Berlin Germany SINGLE:5:100 DOUBLE:3:150` |
| | Change `name`, `address`, `city`, `country` or the base price of a room type | Manager, admin | `rooms:editHotel 7 name "New Name"`<br>`rooms:editHotel 7 double 180` |
| | Delete a hotel without bookings | Manager, admin | `rooms:deleteHotel 7` |
| UC-06 | Show the free rooms for a stay | Customer, manager | `rooms:free 7 2027-03-15 2027-03-17` |
| UC-06 | Show the free rooms for each night of a month. Without a month, it is the current one | Manager | `rooms:availability 7 2027-03` |
| UC-06 | List the numbered rooms | Manager | `rooms:units 7` |
| UC-06 | Add numbered rooms | Manager | `rooms:addRooms 7 SUITE 402 403` |
| UC-07 | Show the price of each night and the total. Each selected room type is `type:rooms`. It does not check whether the rooms are free | Customer, manager | `rooms:quote 7 2027-03-19 2027-03-22 DOUBLE:2 SUITE:1` |
| UC-07 | Show the pricing rules of a hotel | Manager | `rooms:pricing 7` |
| UC-07 | Change the weekend surcharge or the long-stay discount, in percent | Manager | `rooms:editPricing 7 weekend 25`<br>`rooms:editPricing 7 longStay 12.5` |
| UC-07 | Add a peak season with its first night, last night and increase in percent, or delete the one that starts on a date | Manager | `rooms:addSeason 7 "Easter" 2027-03-26 2027-03-29 30`<br>`rooms:deleteSeason 7 2027-03-26` |
| UC-08 | Put a room out of order from its first blocked night until the day it is back in service. If bookings need the room, they are listed and nothing is saved | Manager | `rooms:block 7 202 2027-03-01 2027-03-03 "Water leak"` |
| UC-08 | List the rooms that are out of order now or later. Put one back in service with the ID from this list: a block that has already started ends today, a later one is deleted | Manager | `rooms:blocks 7`<br>`rooms:unblock 7 2` |
| UC-09 | When a room type is sold out for a stay, suggest the next higher type with enough free rooms, and show the price difference. There are no demo bookings yet, so first put both deluxe rooms out of order | Customer, manager | `rooms:block 7 301 2027-03-15 2027-03-17 Paint`<br>`rooms:block 7 302 2027-03-15 2027-03-17 Paint`<br>`rooms:upgrade 7 2027-03-15 2027-03-17 DELUXE:1` |
| | Suggest room numbers, or check the form of one | Everyone | `rooms:numbers DOUBLE 3`<br>`rooms:check 12a` |

### Demo accounts

The password is `1` for all accounts except `loyalty@hotel.com`, which has `demo123`.

| Account | Role |
|---|---|
| `admin@hotel.com` | Admin |
| `manager1@hotel.com` | Manager of the three Istanbul hotels |
| `manager2@hotel.com` | Manager of the four Berlin hotels |
| `customer1@hotel.com`, `customer2@hotel.com`, `guest1@hotel.com` to `guest4@hotel.com`, `loyalty@hotel.com` | Customer |
| `staff1@hotel.com` to `staff8@hotel.com` | Hotel staff. `staff1` and `staff2` work at the small Camel Boutique Hotel Berlin |

To start again with new demo data, drop the database `hotel_booking_osgi` and repeat step 3 of the set-up.

### Two accounts at the same time

Each console has its own login. Karaf allows a second console only after this change, made once while it is stopped:

1. In `karaf/apache-karaf-4.4.14/etc/org.apache.karaf.shell.cfg`, set `sshHost = 127.0.0.1`, so that only your own computer can connect.
2. In `users.properties` in the same folder, remove the `#` at the start of the lines `#karaf = ...` and `#_g_\:admingroup = ...`.

Start Karaf, and open the second console in another terminal:

```sh
karaf/apache-karaf-4.4.14/bin/client -u karaf -p karaf
```

### Features

| Feature | What it installs |
|---|---|
| `hotelbooking-database` | Hibernate, transactions and the connection to MySQL |
| `hotelbooking-shared` | The database, the model, all interface bundles, Booking Data and the login |
| `hotelbooking-rooms` | The shared part, and the implementation, the three pricing rules and the client of Module 2 |
| `hotelbooking-demodata` | Module 2 and the demo accounts, hotels, rooms, pricing rules and one out-of-order room |
| `hotelbooking-shared-test`, `hotelbooking-rooms-test` | The test driver bundles. They print their results in the console |
| `hotelbooking-storagetest` | The storage test. It compares two ways to save data. Cases 6 and 8 each fail for one of them |

## Bundles

Each folder `hotelbooking.*` is one bundle. `MANIFEST.MF` and `component.xml` are written by hand, in `src/main/resources/META-INF`.

| Bundle | Contents |
|---|---|
| `hotelbooking.model` | Entities, DTOs, enums, exceptions and input validation. Shared by all bundles, because the entities link to each other |
| `hotelbooking.bookingdata` `.ifce` `.impl` `.test` | Read-only booking data, so that other modules do not depend on Module 3 |
| `hotelbooking.login` `.ifce` `.impl` `.client` `.test` | Login per console, role check and password hashing |
| `hotelbooking.guest.ifce` | Module 1: accounts and loyalty |
| `hotelbooking.rooms` `.ifce` `.impl` `.client` `.test` | Module 2: hotels, rooms, availability, pricing, out-of-order rooms, upgrade and occupancy report. Still to do: occupancy report (UC-10) |
| `hotelbooking.rule.peakseason`, `.weekend`, `.longstay` | Module 2: one pricing rule each. They implement `IPricingRule`, and `hotelbooking.rooms.impl` uses every rule that is running. A new rule is one more bundle, without a change to the others |
| `hotelbooking.reservation.ifce` | Module 3: bookings, payment, refund and bill |
| `hotelbooking.frontdesk.ifce` | Module 4: staff, front desk and housekeeping |
| `hotelbooking.experience.ifce` | Module 5: hotel search, ranking, reviews and service requests |
| `hotelbooking.demodata` | Demo accounts, hotels, rooms, pricing rules and one out-of-order room |

An `.ifce` bundle has only interfaces. An `.impl` bundle exports no package. A `.client` bundle offers shell commands and knows only the interfaces. A `.test` bundle is a test driver.

## Add a module

1. Copy `hotelbooking.rooms.impl`, `.client` and `.test`, and change the names in `pom.xml`, `MANIFEST.MF` and `component.xml`. Add the new bundles to the root `pom.xml` and to `hotelbooking.features/features.xml`.
2. Implement the interfaces that are already in the `.ifce` bundle of the module. To save data, bind `JpaTemplate` as in `hotelbooking.bookingdata.impl`.
   - `jpaTemplate.tx(em -> ...)` joins the running transaction, or starts one. An exception undoes everything in it.
   - Inside `TransactionType.RequiresNew`, only insert new rows. Changes to existing rows are lost there without an error.
   - If something does not exist or is not the user's, throw `NotFoundException`.
3. The name of a command is the name of its method, so it cannot have a hyphen. In the method, first call `loginService.requireRole(...)` with the allowed roles, and then `InputValidator.requireValid(...)` for what the user typed.
4. Return DTOs to a client, not entities. Outside a transaction, the linked objects of an entity can no longer be loaded.
5. If you use a class from another bundle, add its package to `Import-Package`. Maven does not notice a missing one: it shows up only when the bundle runs in Karaf.
6. Add demo data as one more component in `hotelbooking.demodata`, like `RoomPricingDemoData`. Its reference to `AccountsAndHotelsDemoData` makes it start after the accounts and hotels exist. Let it check first whether its data already exists, because it runs at every start.
