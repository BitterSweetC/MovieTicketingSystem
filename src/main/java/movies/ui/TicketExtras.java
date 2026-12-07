package movies.ui;

import movies.entity.enums.SeatCategory;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.BookingVO;
import movies.entity.vo.ServiceVO;
import movies.entity.vo.TicketVO;
import movies.exception.BookingException;
import movies.service.BookingSystem;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import java.awt.Frame;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The "Order food" and "Seat services" buttons on My Bookings. They work on the e-ticket chosen there,
 * so they only show for a paid booking, and seat services only for a Luxury seat.
 */
final class TicketExtras {

    // The "Seat Delivery" service: it opens the food dialog instead of sending a request.
    private static final String SEAT_DELIVERY = "SV002";

    private final Frame owner;
    private final BookingSystem system;
    private final MyBookingsPanel panel;
    private final BooleanSupplier preferred;
    private final JButton food = new JButton("Order food");
    private final JButton services = new JButton("Seat services");
    private boolean busy;

    TicketExtras(Frame owner, BookingSystem system, MyBookingsPanel panel, BooleanSupplier preferred) {
        this.owner = owner;
        this.system = system;
        this.panel = panel;
        this.preferred = preferred;
        food.addActionListener(event -> withChosenTicket(ticket -> openFood(ticket, false)));
        services.addActionListener(event -> withChosenTicket(this::chooseService));
        panel.addExtraButton(food);
        panel.addExtraButton(services);
        panel.onTicketChosen(this::updateButtons);
    }

    // Called with the chosen e-ticket of a paid booking, or null when there is none.
    private void updateButtons(TicketVO ticket) {
        food.setVisible(ticket != null);
        food.setEnabled(!busy);
        services.setVisible(ticket != null && ticket.getSeatCategory() == SeatCategory.LUXURY);
        services.setEnabled(!busy);
    }

    private void setBusy(boolean value) {
        busy = value;
        food.setEnabled(!value);
        services.setEnabled(!value);
    }

    // Reads the chosen ticket fresh from the system, so a booking cancelled meanwhile is refused.
    private void withChosenTicket(Consumer<BookingExtraVO> action) {
        BookingVO booking = panel.getSelectedBooking();
        TicketVO chosen = panel.getSelectedTicket();
        if (booking == null || chosen == null) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(panel, () -> findTicket(booking.getCustomerId(), chosen.getTicketId()), ticket -> {
            setBusy(false);
            if (ticket != null) {
                action.accept(ticket);
            }
        });
    }

    private BookingExtraVO findTicket(String customerId, String ticketId) {
        for (BookingExtraVO ticket : system.getConfirmedTickets(customerId)) {
            if (ticket.ticketId().equals(ticketId)) {
                return ticket;
            }
        }
        throw new BookingException("This booking is no longer confirmed.");
    }

    private void openFood(BookingExtraVO ticket, boolean toSeat) {
        new FoodOrderDialog(owner, system, panel.getSelectedBooking().getCustomerId(), ticket,
                preferred.getAsBoolean(), toSeat).setVisible(true);
    }

    // Lets the customer pick one of the services this ticket can still use now.
    private void chooseService(BookingExtraVO ticket) {
        String customerId = panel.getSelectedBooking().getCustomerId();
        setBusy(true);
        MovieUiWork.run(panel, () -> system.getAvailableServices(customerId, ticket.ticketId()), available -> {
            setBusy(false);
            if (available == null) {
                return;
            }
            ServiceVO choice = askForService(ticket, available);
            if (choice == null) {
                return;
            }
            if (SEAT_DELIVERY.equals(choice.serviceId())) {
                openFood(ticket, true);
            } else {
                requestService(customerId, ticket, choice);
            }
        });
    }

    private ServiceVO askForService(BookingExtraVO ticket, List<ServiceVO> available) {
        if (available.isEmpty()) {
            JOptionPane.showMessageDialog(panel,
                    "Seat services are available on Luxury tickets during the first 15 minutes of the show.");
            return null;
        }
        return (ServiceVO) JOptionPane.showInputDialog(panel, "Choose a service for " + ticket.location(),
                "Seat services", JOptionPane.PLAIN_MESSAGE, null, available.toArray(), available.get(0));
    }

    // Asks for a confirmation first, then sends the request and shows its reference.
    private void requestService(String customerId, BookingExtraVO ticket, ServiceVO service) {
        int answer = JOptionPane.showConfirmDialog(panel, service.description(), service.name(),
                JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(panel, () -> system.requestService(customerId, service.serviceId(), ticket.ticketId()),
                reference -> {
                    setBusy(false);
                    if (reference != null) {
                        JOptionPane.showMessageDialog(panel, "Service requested for " + ticket.location()
                                + "\nReference: " + reference);
                    }
                });
    }
}
