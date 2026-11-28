# Ensf-480-final-project-

## Project Structure

- `src/flightres/` — Java source files.
- `lib/` — runtime dependency JARs.
- `database/` — database initialization script and file.
- `out/` — compiled files, generated during compilation.
- `design/` - design files.

## Compile

Run from the project root:

```sh
javac -cp "lib/*" -d out src/flightres/*.java
```

Recompile after changing the source code.

## Run

Run from the project root so the application can locate its database schema.

### macOS / Linux

```sh
java -cp "out:lib/*" flightres.AppContext
```

### Windows

```powershell
java -cp "out;lib/*" flightres.AppContext
```

The SQLite database is created automatically on first startup.

## Demo Accounts

Inital accounts are as follows:

| Role | Username | Password |
| --- | --- | --- |
| Administrator | admin | demo1234 |
| Flight Agent | agent | demo1234 |
| Customer | customer | demo1234 |
