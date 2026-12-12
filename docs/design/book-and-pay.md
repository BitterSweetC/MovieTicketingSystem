# Book and pay (Person 2)

This part covers everything from "Continue to checkout" to the e-ticket: holding seats, parking spaces
or admissions, paying, cancelling, My Bookings and the e-ticket. For each class we answer three
questions: what it is for, why it is a subclass, an abstract class or an interface, and what we chose
not to do.

## Classes

| Class | Kind | Package |
|---|---|---|
| Booking | abstract class | entity.po.booking |
| SeatBooking, ParkingBooking, AdmissionBooking | subclasses of Booking | entity.po.booking |
| Ticket | class | entity.po |
| PaymentService | interface | service |
| MockPaymentServiceImpl | implements PaymentService | service.impl |
| BookingManager | class (the book-and-pay use cases) | service.impl |
| BookingSystemImpl | facade, implements BookingSystem | service.impl |
| BookingDao / BookingDaoImpl | interface / JDBC class | dao, dao.impl |
| TransactionManager | class | db |
| PaymentDTO, BookingVO, TicketVO | data carriers | entity.dto, entity.vo |
| PaymentException | exception | exception |
| CheckoutDialog, MyBookingsPanel, TicketCard | Swing screens | ui, ui.components |
| TicketExtras | food and seat service buttons on My Bookings | ui |

### Booking (abstract)

**What it is for.** One purchase: one indoor show, or a drive-in or outdoor double feature that is paid
once. It holds what every booking has: id, 8-character confirmation code, customer, show(s), status,
the times it was created, held until, paid and cancelled, and its tickets. It also holds the rules
every booking shares:
- `holdUntil(now, cutoff)`: 10 minutes, or less if the show starts sooner
- `isActive(now)`: paid, or unpaid and still on hold
- `confirmPayment`, `expire`, `cancelUnpaid` and `cancelPaid`: the only ways to change the status
- `issueTickets`: one ticket per seat, space or person, made only once

**Why abstract.** There is no booking that is "just a booking". What was booked, how it is priced and
what a ticket points to depends on the theater, so those three are abstract:
- `getQuantity()`
- `calculateTotal()`
- `createTicket(i, ...)`

`issueTickets` is written once in Booking and calls `createTicket` for each kind, so the shared rule
lives in one place.

**What we chose not to do.** One Booking class with three optional fields: a seat list, a space list
and a head count. Two of the three would always be empty, and every method would need an if/else on
the theater type. The database still has one `booking` table. The kind of booking comes from the
show's theater type, the same way a screening area gets its kind, so no type column is needed.

### SeatBooking, ParkingBooking, AdmissionBooking

**What they are for.**

| Kind | Theater | What it holds | Total | Tickets |
|---|---|---|---|---|
| SeatBooking | Indoor | seats, each with the price it was sold at | sum of the seat prices | one per seat |
| ParkingBooking | Drive-in | parking spaces, each with its price | sum of the space prices (one price per car) | one per space, covering both movies |
| AdmissionBooking | Outdoor | number of people | people × first show's base price | one general admission per person |

A seat's price is the show's base price plus the theater's surcharge for the seat category, so the
same seat type can cost more in one theater than in another (R02).

**Why subclasses.** Each one *is a* booking and follows the same states and rules, but answers the
three abstract questions in its own way.

**What we chose not to do.** We don't recompute prices from the current show price. Each seat and space
keeps the price it was sold at (`unit_price` in `booking_seat` and `booking_parking`), so a later price
change never changes a booking that already exists.

### Ticket

**What it is for.** One e-ticket of a paid booking. It points to a seat, a parking space, or nothing
(general admission). `getLocationLabel()` gives "A5", "P12" or "General admission".

**What we chose not to do.** A second ticket for the second movie of a double feature. One ticket covers
both shows, because the customer pays once and keeps the same seat or space for both.

### PaymentService (interface) and MockPaymentServiceImpl

**What it is for.** The only way the program takes or gives back money:
- `pay(amount, method)` returns a payment reference
- `refund(reference, amount)` returns a refund reference

Ticket checkout uses it, and so do the Preferred upgrade and food orders.

**Why an interface.** Code that charges the customer should not care how the money moves. Today it
is a simulation (`MockPaymentServiceImpl`). Every method succeeds except "DECLINE", which the demo
uses to show a failed payment. A real gateway, or a test double that always fails, could replace it
without changing BookingManager.

**What we chose not to do.** A real bank connection (R15 says payment is simulated).

### BookingManager

**What it is for.** The book-and-pay use cases:
- `reserveSeats`, `reserveParkingSpaces`, `reserveAdmission`
- `checkout`
- `cancelBooking`
- `findBookingsByCustomerId`
- `getTicketDetails`

It checks every rule and throws a `BookingException` with a message the screen shows as it is.
BookingSystemImpl forwards these calls to it, so the three of us never edit the same service class.

**What we chose not to do.** Putting rules in the screens. A listener only builds a DTO, calls one
method and shows the VO or the error message.

### BookingDao, BookingDaoImpl and TransactionManager

**What they are for.**
- BookingDaoImpl is the only code that writes SQL for bookings. When it reads a booking back, it builds
  the right subclass from the show's area: indoor auditorium, drive-in lot or outdoor area.
- TransactionManager runs one use case on one connection and commits, or rolls back if anything throws.
  All of a use case's statements and locks share one transaction.

**Why an interface for the DAO.** BookingManager only knows *what* it needs (save, lock, find), not how
SQL Server does it.

## Booking states and the hold (B03)

```
   reserve
      |
      v
+-----------+   paid before the hold ends    +-----------+
| RESERVED  | -----------------------------> | CONFIRMED |
+-----------+                                +-----------+
   |      |                                        |
   |      | customer cancels (B02)                 | customer cancels before the show:
   |      v                                        | full refund (Preferred), half (Basic)
   |   +-----------+                               |
   |   | CANCELLED | <-----------------------------+
   |   +-----------+
   |
   | hold ran out (10 minutes, or the show started)
   v
+---------+
| EXPIRED |
+---------+
```

A declined payment leaves the booking RESERVED, so the customer can try again until the hold ends.

- **Holding.** A booking holds its places only while it is CONFIRMED, or RESERVED and before its hold
  ends. The hold ends at the earlier of 10 minutes after reserving and the start of the (first) show.
- **Expiry.** An unpaid booking past its hold time holds nothing at once, even before its status says
  EXPIRED. The status is updated when My Bookings is opened. No background thread is needed.
- **Sales cutoff.** A show stops selling when it starts. A double feature stops when its first movie
  starts, even if the customer came from the second movie.
- **Early booking (B09).** Some shows open early for Preferred members: for the first 24 hours on sale,
  only members can reserve them. Only members can book a movie before its release date. BookingSystemImpl
  asks MemberServices before every reserve, and BookingManager checks again inside its transaction.

## How no double booking works (R16)

Reserving runs in one transaction:
1. Lock the show row(s) with `UPDLOCK`. For a double feature, both shows are locked, lower id first, so
   two bookings can never deadlock.
2. Read what is already taken for the show.
3. If any chosen seat or space is taken, stop with "Sorry, seat A5 was just taken".
4. Otherwise insert the booking and commit.

A second customer who asks for the same seat at the same moment waits at step 1. When the first one
commits, the second reads the seat as taken. A test starts two threads on the same seat at the same
time and checks that exactly one gets it.

For a double feature:
- A parking space is free only if it is free in both shows.
- Outdoor places left are the smaller of the two shows' remaining capacity.
- If either show cannot take the booking, nothing is booked. We never sell half a double feature.

## Why paying twice charges once (B08)

Checkout and cancel both start by locking the booking row, so they wait for each other and can never
both succeed. If checkout finds the booking already CONFIRMED, it returns the same tickets and charges
nothing. The Pay button is also disabled while a payment runs.

A declined payment changes nothing. The booking stays RESERVED and the customer can try again until
the hold ends.

## Cancelling and refunds (B02)

| Booking | Who can cancel | When | What happens |
|---|---|---|---|
| On hold (unpaid) | the customer who made it | any time before the hold ends | its places are free again at once; for a double feature, both shows are freed together |
| Paid | the customer who made it | before the (first) show starts | refund through PaymentService (all of it for a Preferred member, half for Basic), then CANCELLED with the refund reference; food ordered for the booking is refunded in full |

The amount comes from `Booking.refundFor(paid, memberLevel)`, so the rule lives in one place, and the
cancel screen tells a Basic customer how much they get back before they confirm. A cancelled booking is kept with its cancel time, so
My Bookings still shows it.

Food orders are refunded in full whatever the membership, because a booking can only be cancelled before the
show starts, so nothing has been picked up yet. The food refunds run in the same transaction as the ticket
refund, and each one is saved in `food_order_history.refund_reference`, so a food order is never refunded twice.

## How the objects map to the tables

| Object | Table(s) |
|---|---|
| Booking (all three kinds) | booking |
| its show(s) | booking_show (1 row, or 2 for a double feature) |
| SeatBooking's seats and prices | booking_seat |
| ParkingBooking's spaces and prices | booking_parking |
| AdmissionBooking's head count | booking.admission_count |
| Ticket | ticket (seat_id or space_id, or neither for general admission) |

## Screens

**CheckoutDialog.** The last step after choosing seats, spaces or a number of people. It shows:
- the order summary, one line per seat or space with its price, then the total
- a countdown of the hold; at zero, paying is turned off
- three ways to pay: card, cash, or a declined card for the demo

The booking can be cancelled from here, which releases its places. Closing the window keeps the hold,
so the customer can still pay from My Bookings until it ends. After paying it shows the e-tickets.

**MyBookingsPanel.** Every booking of the customer, newest first, with its status:
- on hold until a time, paid, cancelled, refunded or expired
- a booking on hold can be paid or cancelled here
- a paid booking shows its e-tickets and can be cancelled before the show (full refund for Preferred, half for Basic)
- food can be ordered for the chosen e-ticket, and seat services requested for a Luxury seat (TicketExtras)

**TicketCard.** One e-ticket (B07):
- the movie, or both movies of a double feature
- theater, area, day and time(s)
- seat (with its category), parking space or general admission
- the confirmation code and the ticket number

## Bonus features in this part

- **B02.** Cancel an unpaid booking. Its places go back on sale at once.
- **B03.** 10-minute hold with a countdown. Sales close when the (first) show starts.
- **B07.** E-ticket with an 8-character confirmation code. Codes use letters and digits without
  look-alikes such as 0/O and 1/I.
- **B08.** Pressing Pay twice pays once and returns the same tickets.

## For the UML

The finished diagrams are in `docs/uml/`. For this part:

- Booking, its three subclasses, Ticket and Money: `06-domain`
- BookingManager, BookingSystemImpl and PaymentService: `03-services`
- BookingDao and BookingDaoImpl: `04-data-access`
- TransactionManager: `05-database`
- PaymentDTO: `07-dto`; BookingVO and TicketVO: `08-vo`
- BookingException and PaymentException: `09-exceptions`
- CheckoutDialog, MyBookingsPanel and TicketCard: `02-presentation`

The outline below lists the members of the main classes.

```
<<abstract>> Booking
  - bookingId: String
  - confirmationCode: String
  - customerId: String
  - shows: List<Show> {1 or 2, earliest first}
  - status: BookingStatus
  - createdAt, expiresAt: DateTime
  - paidAt, cancelledAt: DateTime?
  - paymentReference, refundReference: String
  - tickets: List<Ticket>  (composition 0..*)
  + holdUntil(now, cutoff): DateTime {static}
  + isActive(now): boolean
  + isHoldOver(now): boolean
  + confirmPayment(reference, now): void
  + expire(now): boolean
  + cancelUnpaid(now): void
  + cancelPaid(now, refundReference): void
  + issueTickets(issuedAt): List<Ticket>
  + getQuantity(): int {abstract}
  + calculateTotal(): Money {abstract}
  + getLocationLabels(): List<String> {abstract}
  # createTicket(index, ticketId, issuedAt): Ticket {abstract}

SeatBooking extends Booking         - seatPrices: Map<Seat, Money>
ParkingBooking extends Booking      - spacePrices: Map<ParkingSpace, Money>
AdmissionBooking extends Booking    - admissionCount: int, - pricePerPerson: Money

Ticket
  - ticketId: String, - seat: Seat?, - parkingSpace: ParkingSpace?, - issuedAt: DateTime
  + getLocationLabel(): String

<<interface>> PaymentService
  + pay(amount: Money, paymentMethod: String): String
  + refund(paymentReference: String, amount: Money): String
MockPaymentServiceImpl implements PaymentService

BookingManager
  + reserveSeats(SeatReservationDTO): BookingVO
  + reserveParkingSpaces(ParkingReservationDTO): BookingVO
  + reserveAdmission(AdmissionReservationDTO): BookingVO
  + checkout(PaymentDTO): List<TicketVO>
  + cancelBooking(customerId, bookingId): BookingStatus
  + findBookingsByCustomerId(customerId): List<BookingVO>
  + getTicketDetails(ticketId): TicketVO
```

Relationships:
- Booking 1 -> 1..2 Show (association).
- Booking 1 -> 0..* Ticket (composition).
- SeatBooking -> Seat and ParkingBooking -> ParkingSpace (association, with the price each was sold at).
- Ticket -> Seat 0..1 and Ticket -> ParkingSpace 0..1.
- BookingManager uses BookingDao, ShowDao, TheaterDao, TransactionManager and PaymentService.
- BookingSystemImpl uses BookingManager, MemberServices and FoodService.
