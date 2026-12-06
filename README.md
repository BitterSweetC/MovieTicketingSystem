# Movie Ticketing System

Run the `movies.Main` class with the JDK 17 and the jars in `lib/` and `lib/test/` on the classpath.
Copy `src/main/resources/db.properties.example` to `db.properties` in the same directory and set
the SQL Server credentials. Run from the project root so the SQL files can be found.

The app creates and seeds `movie_ticketing` on first launch if the database is missing or empty.
Later launches keep bookings, accounts, and movie view counts. To **erase all data and restore
the sample data**, explicitly run `sql/01_schema.sql` and the numbered files in `sql/data/`,
or call `DatabaseLoader.reload()` from a deliberate reset action.

On startup, `sql/02_repeat_showtimes.sql` adds earlier indoor showtimes where an auditorium has
room for a second screening. This also updates an existing database without deleting bookings;
running it again does not duplicate shows. The original outdoor and drive-in double features
keep their paired schedules.

Then `sql/03_sample_bookings.sql` sells seats for the coming week. A seat map shows a seat as taken
only when an active booking holds it, so for every indoor show from today to 6 days ahead that is
on sale to everyone, the box office (customer `C000`, which has no login) buys about a tenth of the
standard seats as paid bookings with tickets. Each launch only adds bookings for shows that do not
have them yet. The first run takes several seconds; later launches take well under a second.
