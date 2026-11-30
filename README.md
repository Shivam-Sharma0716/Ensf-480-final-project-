# ENSF 480 Final Project — Flight Reservation System (Group 11)

Stand-alone Java Swing application with a local SQLite database, built in three layers.

## Team responsibilities

| Member | Area |
| --- | --- |
| Member 1 | Customer & Search: role selection / login, flight search and details |
| Member 2 | Booking & Payment: make, change and cancel reservations, simulated payment |
| Member 3 | Admin, Flight Management & Persistence: SQLite database, DAOs, admin CRUD |
| Member 4 | Integration, Patterns & Quality: three-layer packaging, design patterns, Monthly Promotion News, class / use-case diagrams, packaging |

## Project structure

```
src/flightres/
  Main.java                      application entry point (JAR Main-Class)
  presentation/                  Presentation layer  — «boundary» views (Swing)
  business/control/              Business layer      — «control» controllers, services, strategies, observers
  business/entity/               Business layer      — «entity» domain objects
  data/                          Data layer          — database manager and DAOs (SQLite)
database/schema.sql              database schema (also packaged inside the JAR)
lib/                             SQLite JDBC driver and its logging dependency
design/                          UML diagrams, all made in draw.io (see "Design documents" below)
build.sh                         builds the JAR, the source zip and the submission zip
```

Dependencies only point downward: presentation → control → data, and every layer → entity.
No view uses a DAO; views obtain controllers from `AppContext`.

## Design documents

All diagrams are draw.io files (open in draw.io / diagrams.net) with PNG exports next to them.

| File | Contents |
| --- | --- |
| `design/uml/UseCaseDiagram.drawio` / `.png` | System use-case diagram (all actors and use cases) |
| `design/uml/ClassDiagram.drawio` | Page 1: class diagram overview (stereotypes, relationships, multiplicities); pages 2-6: every class with attributes and operations, alphabetical |
| `design/uml/ClassDiagram_1_Overview.png` … `ClassDiagram_6_….png` | PNG export of each class-diagram page |
| `design/uml/PackageDiagram.drawio` / `.png` | Package diagram: three layers, their classes and dependencies |
| `design/booking and payment.drawio` | Booking and payment activity, sequence and state transition diagrams |

The class and package diagrams were generated from the compiled source, so they match the implementation.

## Run the JAR

The JAR is built by `build.sh` (below) and is included in the submission zip.

```sh
java -jar submission/FlightReservationSystem.jar
```

Works from any folder (Java 17 or newer). On first start it creates `database/flight_res.db`
in the current folder and loads demo data (accounts, 6 routes, 3 aircraft, 252 flights over the next 14 days).
Delete that file to start fresh.

## Build

```sh
sh build.sh
```

Produces `submission/FlightReservationSystem.jar`, `submission/FlightReservationSystem_Source.zip` and
`submission/Group11_FlightReservationSystem_Submission.zip` (the single zip to upload: JAR + source zip).

For development without the JAR (from the project root):

```sh
javac -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*" flightres.Main        # Windows: java -cp "out;lib/*" flightres.Main
```

## Demo accounts (password for all: `demo1234`)

| Role | Username |
| --- | --- |
| System Administrator | `admin` |
| Flight Agent | `agent` |
| Customer | `customer` |
| Customer | `jane` |

Simulated payment test numbers (any name, a future expiry such as `12/29`, any 3-digit CVV, any 4-digit PIN):
credit `4111 1111 1111 1111`, debit `4000 0000 0000 0002`. Card numbers are checked with the Luhn checksum.

## Design patterns (rubric: implement and identify at least three)

Each class taking part is marked with a `DESIGN PATTERN:` comment naming its role.

1. **Singleton** — `data/DatabaseManager`. Private constructor, private static `instance`,
   public static `getInstance()`. The booking transactions require exactly one shared SQLite
   connection; the pattern enforces it.
2. **Strategy** — interface `business/control/PaymentStrategy`; concrete strategies
   `CreditCardPayment` and `DebitCardPayment` (sharing `CardPayment`); context `BookingController`
   (`setPaymentStrategy()`, `processPayment()`). Each method validates its own details and creates
   the `Payment`; the controller never checks which method was chosen.
3. **Observer** — subject interface `PromotionSubject` (`register`, `remove`, `notifyObserver`)
   implemented by `PromotionService`; observer interface `PromotionObserver` (`update`) implemented by
   `CustomerInbox` (one per subscribed customer, saves the news to their inbox) and
   `MainDashboardView` (shows news live to a logged-in customer). Subscribing registers an observer;
   unsubscribing removes it; publishing a month's news notifies all of them.

## Where each rubric feature is in the GUI

| Rubric item | How to show it |
| --- | --- |
| GUI starts with role choice | Start screen: Customer / Flight Agent / System Administrator |
| Search / view flights | Customer or agent → Search Flights (origin, destination, date, airline) → View Details. Also View Flight Schedule |
| Booking management | Flight details → Book This Flight → payment → confirmation screen. View My Bookings → View Confirmation / Change Flight / Cancel Reservation |
| Customer management | Agent → Manage Customers, or admin → Customers tab (add, edit, delete) |
| Payment simulation | Payment form (credit or debit); fare differences on a flight change are charged or refunded |
| Flight management | Admin → Flights tab (add, edit, delete, Remove Outdated), plus Routes and Aircraft tabs |
| Monthly Promotion News | Published automatically on the first day of each month (checked at start-up and hourly). Admin → Promotions → **Simulate 1st of Next Month** or **Publish Promotion**; then log in as `customer` → unread-news popup → View Promotion News. Subscribe/unsubscribe from the customer dashboard |
| Database connectivity | SQLite via `DatabaseManager` and the DAOs in `flightres.data` |
