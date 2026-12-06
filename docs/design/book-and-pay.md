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
