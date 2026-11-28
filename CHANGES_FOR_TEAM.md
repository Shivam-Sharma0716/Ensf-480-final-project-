# Integration changes (Member 4) — read your section before the demo

The application behaves as before for the user. What changed is where classes live and a few
method names, so the code matches the three-layer design and the class diagram in `design/uml/`.
The database schema is unchanged, so an existing `database/flight_res.db` still works; delete it
if you want the new demo flights.

## Everyone

- Every class moved out of the single `flightres` package:
  - `flightres.presentation` — all views
  - `flightres.business.control` — controllers, `AppContext`, `PromotionService`, payment strategies, observer types
  - `flightres.business.entity` — `User`, `Flight`, `ScheduledFlight`, `Route`, `Aircraft`, `SearchCriteria`, `PromotionNews`, **new** `Reservation`, `Payment`, `ReservationStatus`, `PaymentStatus`
  - `flightres.data` — `DatabaseManager`, `JdbcSupport`, `PersistenceException`, all DAOs, `BookingStore`, **new** `DemoDataSeeder`
- Entry point is now `flightres.Main` (was `AppContext.main`).
- Views no longer touch DAOs. They get controllers from `AppContext`:
  `loginController()`, `searchController()`, `bookingController(User)`, `adminController(User)`, `promotionService()`.
- The diagrams that must match the code are generated from the compiled classes:
  `design/uml/ClassDiagram_*.png`, `UseCaseDiagram.png`, `PackageDiagram.png` (and editable `.drawio`).
  There is no `Customer`, `ReservationDAO`, `PaymentController`, `PaymentView`-as-controller or `BookingView` class.
  Customers are `User` objects with role `CUSTOMER`. Please remove those names from your diagrams.

## Member 1 — Customer & Search

- `LoginView`: now opens on a role-selection screen (three buttons) and then the username/password form.
  Kept: `displayRoleSelection()`, `submitCredentials()`, `displayLoginError()`. The role combo box is gone.
- `MainDashboardView`: constructor is now `MainDashboardView(User, LoginController)`. New **View Flight Schedule**
  button. It also implements `PromotionObserver` (`update(PromotionNews)`).
- `SearchView`: constructor is now `SearchView(SearchController, BookingController)` (no `FlightDAO`).
  Airlines come from `SearchController.getAirlines()`.
  **Search sequence diagram:** replace `SearchView → FlightDAO.getAirlines()` with `SearchView → SearchController.getAirlines()`.
- `SearchController`: new `getAirlines()` and `getFlightSchedule()`; search methods unchanged.
- New `FlightScheduleView` (schedule table), opened from the dashboard.
- `LoginController.hasPermission`: new actions `VIEW_SCHEDULE` and `PROMOTIONS`.

## Member 2 — Booking & Payment

- `BookingController` has no `JOptionPane` code any more; the views collect input.
  - Constructor: `BookingController(BookingStore, User session, FlightDAO, UserDAO)`
  - `startBooking(Flight, String customerUsername): Reservation` (was `startBooking(Flight): void`)
  - `setPaymentStrategy(PaymentStrategy)`. The Strategy pattern context; used by `processPayment(amountCents)`.
  - `history(String customerUsername): List<Reservation>` (opening the window moved to the view)
  - `changeReservation(customer, Reservation, Flight replacement): Reservation`
  - `cancelReservation(customer, Reservation): Reservation`
    (these two replace `change(customer, entry, boolean cancel)`)
  - New: `findAlternativeFlights(Reservation)`, `fareDifferenceCents(Reservation, Flight)`, `resolveCustomer(String)`,
    `requiresCustomerSelection()`. Removed: `paymentChoice`, `message`, `customer()`.
- `BookingStore` (now public, `flightres.data`). Your transaction, seat and fare SQL is unchanged.
  - `book(owner, Flight, Payment): Reservation`, `history(owner): List<Reservation>`, new `find(owner, code)`,
    `change(owner, Reservation, Flight replacement, Payment adjustment): Reservation`
  - `BookingStore.Entry` is replaced by the `Reservation` entity; each reservation holds its `Payment` list.
  - Confirmation codes are now 8 characters (e.g. `C9AD02B6`).
- New views: `PaymentView` (credit/debit form) and `BookingConfirmationView` (generated confirmation).
  `FlightDetailsView` → Book This Flight → `PaymentView` → `BookingConfirmationView`.
- `BookingHistoryView`: constructor `(BookingController, String customer)` + `displayHistory()`.
  Change Flight now lists available flights on the same route (no typing a flight ID); new View Confirmation button.
- **Payment state diagram:** use the `PaymentStatus` values. Charge: `PENDING` → `SUCCEEDED` (transaction commits)
  or `FAILED` (rolls back). Refund: `PENDING` → `REFUNDED` or `FAILED`. A payment becomes `PENDING` when a
  strategy validates the card details. Invalid details mean no payment object is created.
- **Reservation state diagram:** `CONFIRMED` (booking committed) → `CONFIRMED` (flight changed, same code)
  → `CANCELLED` (cancelled; seat released, refund recorded). Matches `ReservationStatus`.
- **Book Flight sequence:** `FlightDetailsView` → `PaymentView` (customer enters details) →
  `BookingController.setPaymentStrategy(strategy)` → `startBooking(flight, customer)` → `processPayment(amount)` →
  `PaymentStrategy.pay(amount)` returns `Payment` → `BookingStore.book(owner, flight, payment)` returns `Reservation` →
  `payment.complete()` → `BookingConfirmationView.displayConfirmation()`.
- **Cancel sequence:** `BookingHistoryView` → `BookingController.cancelReservation(customer, reservation)` →
  `reservation.ensureModifiable()` → `Payment.refund(amount, method)` → `BookingStore.change(owner, reservation, null, refund)`
  returns updated `Reservation`.

## Member 3 — Admin, Flight Management & Persistence

- `DatabaseManager` is a **Singleton**: private constructor, `getInstance()`, `getConnection()` (was `connection()`).
  It creates the `database/` folder if missing, runs the schema automatically, and reads `schema.sql` from inside the JAR.
- `AppContext` moved to `flightres.business.control` and no longer has `main()`. Demo accounts moved to the new
  `DemoDataSeeder`, which also loads routes, aircraft and flights when the database is empty (same demo logins plus `jane`).
- `User.restore(...)` is now public (called from the data package).
- `AdminController` constructor also takes `PromotionService`. New: `removeOutdatedFlights()`, `listPromotions()`,
  `countPromotionRecipients()`, `publishPromotion()`, `simulateFirstOfNextMonth()`, `canManagePromotions()`.
  Deleting a flight, route, aircraft or customer that is still referenced now shows a readable message
  instead of the raw SQLite error.
- `FlightDAO.deleteOutdated(cutoff)` is new. It removes flights that have already arrived and have no reservations.
- `AdminDashboardView`: new **Promotions** tab and **Remove Outdated** button on the Flights tab.
- **Package diagram:** `design/uml/PackageDiagram.png` / `.drawio` matches the code (packages, classes, public markers,
  dependencies). Use it as-is or as the basis for yours, and add the class-list table from it.
- **Flight state diagram:** unchanged rules (`AdminController.saveFlight`): `SCHEDULED` → `CANCELLED` or `DEPARTED`,
  `DEPARTED` → `ARRIVED`.
