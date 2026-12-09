# Movie Ticketing System

Run the `movies.Main` class with the JDK 17 and the jars in `lib/` and `lib/test/` on the classpath.
Copy `src/main/resources/db.properties.example` to `db.properties` in the same directory and set
the SQL Server credentials. Run from the project root so the SQL files can be found.

The app creates and seeds `movie_ticketing` on first launch if the database is missing or empty.
Later launches leave the database as it is, so they keep bookings, accounts, and movie view counts.
To **erase all data and restore the sample data**, explicitly run `sql/01_schema.sql` and the
numbered files in `sql/data/`, or call `DatabaseLoader.reload()` from a deliberate reset action.
