# ENSF 480 Final Project

## Project Structure

- `src/flightres/` — Java source files.
- `lib/` — runtime dependency JARs.
- `database/` — database initialization script and local database files.
- `out/` — compiled files, generated during compilation.
- `design/` — design documents and diagrams.

## Compile

Run from the project root:

```sh
javac -cp "lib/*" -d out src/flightres/*.java
```

Recompile after changing the source code.

## Run

Run from the project root:

### macOS / Linux

```sh
java -cp "out:lib/*" flightres.AppContext
```

### Windows

```powershell
java -cp "out;lib/*" flightres.AppContext
```

The SQLite database is created automatically on first startup.

These commands are for development. Member 4 will package the
integrated application as an executable JAR for final submission.

## Demo Accounts

The following accounts are created automatically if they do not
already exist:

| Role | Username | Password |
| --- | --- | --- |
| Administrator | admin | demo1234 |
| Flight Agent | agent | demo1234 |
| Customer | customer | demo1234 |

## TODO

BookingController is currently a temporary placeholder.
Member 2 will replace it with the booking implementation.
Booking history and payment functionality still require integration.