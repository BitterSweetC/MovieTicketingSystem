# Movie Ticketing System

A desktop app for buying movie tickets, written in Java 8 with a Swing GUI and a SQL Server
database (plain JDBC). Customers pick a city and a night, find a movie, choose seats, parking
spaces or admission tickets, pay (simulated), and manage their bookings. It is our CS611 final project.

## What it does

- **Three kinds of theaters.** Indoor theaters sell seats (Basic, Enhanced and Luxury, each with its own price).
  Drive-ins sell parking spaces, and outdoor theaters sell admission for a number of people. Drive-in and
  outdoor shows are double features: one ticket covers both movies.
- **Find a movie.** Filter by city, night, genre and release date, search by title, and sort by most
  popular (opening a movie counts as a view) or newest.
- **Book and pay.** A seat map shows which seats are free. A booking is held for 10 minutes, with a
  countdown in checkout, or until the show starts. Payment is simulated: the card, cash and declined-card
  options never contact a bank. Pressing Pay twice only charges once. Two customers can never get the
  same seat: the show is locked in the database while a booking is saved.
- **My Bookings.** Every booking shows its e-tickets with an 8-character confirmation code. An unpaid hold
  can be paid or cancelled. A paid booking can be cancelled before the show: a Preferred member gets
  everything back on the tickets, a Basic customer half. Food ordered for the booking is always refunded in full.
- **Accounts and extras.** Register, sign in, edit your profile, change your password, order food from
  the theater's concession stand or delivery. For paid indoor tickets, Preferred members in any seat
  and regular customers in Luxury seats can choose **Order food → Delivery to my seat** in advance
  until 15 minutes after showtime. Other seat services require a Luxury ticket and are available
  during the first 15 minutes of the show.
- **Preferred membership** ($40, simulated). It gives a full refund on cancelled bookings, 5% off food,
  booking movies before their release date, and booking some shows 24 hours before everyone else.

## UML class diagrams

- Overview — [`docs/uml-class-diagram.png`](docs/uml-class-diagram.png) ([draw.io source](docs/uml-class-diagram.drawio))
- Diagrams by layer — [`docs/uml/`](docs/uml/) contains PNG images and editable draw.io files.

## Design Patterns

| Pattern | How the project uses it |
|---|---|
| Abstract Factory | [`TheaterFamilyFactory`](src/main/java/movies/dao/impl/TheaterFamilyFactory.java) creates matching theaters and screening areas. For example, `IndoorFamilyFactory` pairs an `IndoorTheater` with an `IndoorAuditorium`. |
| Strategy | [`MovieCatalog.searchMovies()`](src/main/java/movies/service/impl/MovieCatalog.java) uses `PopularitySort` to rank movies by views or `ReleaseDateSort` to show the newest first. Both break ties by title. |
| Template Method | [`Booking.issueTickets()`](src/main/java/movies/entity/po/booking/Booking.java) checks payment and returns existing tickets if available. Otherwise, it calls `getQuantity()` and `createTicket()` to issue one ticket per seat, space, or person. |
| Factory Method | [`Booking.createTicket()`](src/main/java/movies/entity/po/booking/Booking.java) lets `SeatBooking`, `ParkingBooking`, and `AdmissionBooking` create a ticket for a seat, a parking space, or general admission. |
| Facade | [`BookingSystemImpl`](src/main/java/movies/service/impl/BookingSystemImpl.java) gives the GUI one interface for movie searches, bookings, membership, and food orders. It delegates each request to the corresponding service. |
| Virtual Proxy | [`PosterIcon`](src/main/java/movies/ui/components/PosterIcon.java) waits until Swing first paints a poster to load and scale it. Posters with the same URL and dimensions share the cached image. |
| Mediator | [`MainFrame`](src/main/java/movies/ui/MainFrame.java) implements `Navigator` so panels can request a screen change without knowing each other. It chooses the seat, parking, or admission screen for a show. |

## What you need

- **JDK 8**
- **SQL Server**, for example SQL Server Developer/Express on Windows, or the Docker image on a Mac
- The SQL Server JDBC driver, already included in `lib/`

### SQL Server on a Mac (Docker)

```bash
docker run -d --name sqlserver -e ACCEPT_EULA=Y -e "MSSQL_SA_PASSWORD=<your password>" \
  -p 1433:1433 --platform linux/amd64 mcr.microsoft.com/mssql/server:2022-latest
```

SQL Server needs a strong password: at least 8 characters, using upper case, lower case, digits and symbols.
On Apple Silicon, Docker runs the image through Rosetta, and the first start can take a minute.

### SQL Server on Windows

Install SQL Server Developer or Express, turn on **SQL Server and Windows Authentication** mode, set a
password for `sa`, and in SQL Server Configuration Manager turn on **TCP/IP** on port 1433.

## Setup

1. Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`.
2. Put your SQL Server password in `db.password`. Change `db.url` if your server isn't on `localhost:1433`.

`db.properties` is git-ignored, so the password is never committed.

The database itself needs no setup. On the first launch, the app creates `movie_ticketing` and loads the
sample data from `sql/`. Later launches keep everything: accounts, bookings and view counts.

## Run

**IntelliJ IDEA:** select JDK 8 as the Project SDK and run the **Movie Ticketing** run configuration (main class
`movies.Main`). It already uses the project folder as the working directory, so the `sql/` files are found.

**Command line** (macOS and Linux), from the project folder with JDK 8 on your PATH:

```bash
mkdir -p out
javac -encoding UTF-8 -d out -cp "lib/*" $(find src/main/java -name "*.java")
java -cp "out:src/main/resources:lib/*" movies.Main
```

On Windows (Command Prompt):

```bat
if not exist out mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib/*" @sources.txt
java -cp "out;src/main/resources;lib/*" movies.Main
```

## Trying it out

1. Click **Create account** and register (password at least 8 characters, username 3–20 letters,
   numbers or underscores). Then sign in with your email or username.
2. Pick a movie and a showtime, choose seats, and pay with **Bank card (simulated)**. Choose
   **Declined card** to see a failed payment.
3. Open **My Bookings** to see the e-tickets, order food, or cancel.
4. Click **Upgrade** to become a Preferred member and compare the refund when you cancel.

To see the other theater types, open a movie playing in **Los Angeles**: Paramount Drive-In
(parking spaces) and Cinespia at Hollywood Forever (outdoor admission).

The sample data has 44 movies and 7 theaters in Boston, New York and Los Angeles. Showtimes are
created relative to the moment the data is loaded, so there are always upcoming shows.

## Resetting the data

To erase everything and reload the sample data, drop the `movie_ticketing` database (for example in
SSMS or Azure Data Studio) and start the app again. It reloads the sample data on launch. Do this too if
your database was created by an older version of the project and the app reports a missing table.

## Project layout

```
src/main/java/movies/
  Main.java        wires everything together and starts the GUI
  ui/              Swing screens and dialogs
  service/         the BookingSystem interface the GUI talks to, plus services
  service/impl/    BookingSystemImpl (facade), MovieCatalog, BookingManager, MemberServices, food, payment
  dao/, dao/impl/  database access with JDBC, one DAO per area
  entity/          po (domain objects: theaters, screening areas, bookings, tickets), vo/dto (data for the GUI), enums, Money
  db/              connections, transactions, and loading the SQL files
  exception/       BookingException, PaymentException, DataAccessException
src/main/resources/ posters and db.properties.example
sql/               01_schema.sql, 02_food_order_history.sql and the sample data in sql/data/
docs/design/       design notes (book-and-pay.md)
docs/uml/          UML diagrams, one per layer: startup, screens, services, data access,
                   database, domain, DTOs, VOs, exceptions (.png to view, .drawio to edit in draw.io)
docs/uml-class-diagram.png  how the layers fit together
docx/              planning and database documents
```

The GUI only talks to the `BookingSystem` interface. `BookingSystemImpl` passes each call to the service that owns it, the services use the DAOs, and the DAOs run SQL through JDBC.

## Team

| Who | Part |
|---|---|
| YUHENG GUO | Finding a movie: browse, search, filters, popularity, showtimes; the SQL schema data; choose seat; the UML |
| Aum Ghelani | Booking and paying: seat, parking and admission bookings, checkout, My Bookings, e-tickets, cancelling; the UML |
| Wei-Tung Hung | Accounts and extras: sign in, register, Account Center, Preferred membership, food and seat services; the UML|
