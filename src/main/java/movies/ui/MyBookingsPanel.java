package movies.ui;

import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.Color;
import movies.ui.components.Theme;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.CustomerVO;
import movies.entity.vo.ServiceVO;
import movies.service.BookingSystem;

/** Confirmed tickets and the account services available for each ticket. */
public final class MyBookingsPanel extends JPanel {
    private final Frame owner;
    private final BookingSystem system;
    private final CustomerVO customer;
    private final DefaultListModel<BookingExtraVO> model = new DefaultListModel<>();
    private final JList<BookingExtraVO> tickets = new JList<>(model);
    private final JLabel status = new JLabel();
    private final JButton food = new JButton("Order food");
    private final JButton services = new JButton("Seat services");
    private final JButton refund = new JButton("Cancel and refund");
    private boolean busy;

    public MyBookingsPanel(Frame owner, BookingSystem system, CustomerVO customer) {
        super(new BorderLayout(0, 12));
        this.owner = owner;
        this.system = system;
        this.customer = customer;
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE, 2),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        status.setForeground(Theme.ON_ACCENT);
        tickets.setBackground(Theme.TOOLBAR);
        tickets.setForeground(Theme.ON_ACCENT);
        tickets.setSelectionBackground(Theme.ACCENT);
        tickets.setSelectionForeground(Theme.ON_ACCENT);
        tickets.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tickets.addListSelectionListener(event -> updateButtons());
        add(status, BorderLayout.NORTH);
        JScrollPane ticketList = new JScrollPane(tickets);
        ticketList.getViewport().setBackground(Theme.TOOLBAR);
        ticketList.setBorder(BorderFactory.createLineBorder(Theme.ACCENT));
        add(ticketList, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        AccountStyle.styleButton(food, Theme.ACCENT);
        AccountStyle.styleButton(services, Theme.TOOLBAR);
        AccountStyle.styleButton(refund, Theme.TOOLBAR);
        food.setPreferredSize(null);
        services.setPreferredSize(null);
        refund.setPreferredSize(null);
        actions.add(food);
        actions.add(services);
        actions.add(refund);
        add(actions, BorderLayout.SOUTH);
        refund.setVisible(customer.level() == 1);
        food.addActionListener(event -> new FoodOrderDialog(
                owner, system, customer.customerId(), tickets.getSelectedValue(), customer.level() == 1, false)
                .setVisible(true));
        services.addActionListener(event -> showSeatServices());
        refund.addActionListener(event -> refundBooking());
        refresh();
    }

    private void refresh() {
        setBusy(true);
        status.setText("Loading confirmed tickets…");
        MovieUiWork.run(this, () -> system.getConfirmedTickets(customer.customerId()), result -> {
            model.clear();
            if (result == null) {
                status.setText("Could not load confirmed tickets.");
            } else {
                result.forEach(model::addElement);
                status.setText(result.isEmpty() ? "You have no confirmed tickets." : "Select a ticket");
                if (!model.isEmpty()) {
                    tickets.setSelectedIndex(0);
                }
            }
            setBusy(false);
        });
    }

    private void showSeatServices() {
        BookingExtraVO ticket = tickets.getSelectedValue();
        if (ticket == null) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(this, () -> system.getAvailableServices(customer.customerId(), ticket.ticketId()),
                servicesAvailable -> {
                    setBusy(false);
                    if (servicesAvailable == null) {
                        return;
                    }
                    if (servicesAvailable.isEmpty()) {
                        JOptionPane.showMessageDialog(this,
                                "Seat services are available on Luxury tickets during the first 15 minutes.");
                        return;
                    }
                    ServiceVO choice = (ServiceVO) JOptionPane.showInputDialog(this,
                            "Choose a service for " + ticket.location(), "Seat services",
                            JOptionPane.PLAIN_MESSAGE, null, servicesAvailable.toArray(), servicesAvailable.get(0));
                    if (choice != null) {
                        requestService(ticket, choice);
                    }
                });
    }

    private void requestService(BookingExtraVO ticket, ServiceVO service) {
        if ("SV002".equals(service.serviceId())) {
            new FoodOrderDialog(owner, system, customer.customerId(), ticket, customer.level() == 1, true)
                    .setVisible(true);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, service.description(), service.name(),
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(this, () -> system.requestService(customer.customerId(), service.serviceId(), ticket.ticketId()),
                reference -> {
                    setBusy(false);
                    if (reference != null) {
                        JOptionPane.showMessageDialog(this, "Service requested for " + ticket.location()
                                + "\nReference: " + reference);
                    }
                });
    }

    private void refundBooking() {
        BookingExtraVO ticket = tickets.getSelectedValue();
        if (ticket == null || JOptionPane.showConfirmDialog(this,
                "Cancel all tickets in booking " + ticket.confirmationCode() + " and request a full refund?",
                "Cancel booking", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(this, () -> system.cancelConfirmedBooking(customer.customerId(), ticket.bookingId()),
                result -> {
                    if (result != null) {
                        JOptionPane.showMessageDialog(this, "Booking cancelled. Simulated refund completed.");
                        refresh();
                    } else {
                        setBusy(false);
                    }
                });
    }

    private void setBusy(boolean value) {
        busy = value;
        updateButtons();
    }

    private void updateButtons() {
        BookingExtraVO ticket = tickets.getSelectedValue();
        boolean selected = !busy && ticket != null;
        food.setEnabled(selected);
        services.setEnabled(selected && "LUXURY".equals(ticket.seatCategory()));
        refund.setEnabled(selected && customer.level() == 1);
    }
}
