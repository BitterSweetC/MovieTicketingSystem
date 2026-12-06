package movies.ui;

import movies.entity.dto.PaymentDTO;
import movies.entity.enums.BookingStatus;
import movies.entity.enums.VenueType;
import movies.entity.vo.BookingVO;
import movies.entity.vo.TicketVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.TicketCard;
import movies.ui.components.TicketStub;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The last booking step: the order summary, a countdown of the 10-minute hold (B03), the payment
 * (simulated), and a way to give the seats back. After paying it shows the e-tickets (B07).
 * The Pay button is disabled while a payment runs, and paying twice charges once anyway (B08).
 */
public final class CheckoutDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(171, 176, 186);
    private static final Color BLUE = new Color(58, 139, 216);
    private static final Color QUIET = new Color(51, 55, 63);
    private static final Color RED = new Color(239, 143, 134);
    private static final Color GREEN = new Color(96, 196, 132);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final transient BookingVO booking;

    private final JPanel content = new JPanel(new BorderLayout());
    private final JLabel countdown = label(" ", 15, WHITE, Font.BOLD);
    private final JRadioButton card = choice("Bank card (simulated)", true);
    private final JRadioButton cash = choice("Cash at the box office (simulated)", false);
    private final JRadioButton declined = choice("Declined card (demo of a failed payment)", false);
    private final JButton pay = new JButton();
    private final JButton release = new JButton("Cancel booking");
    private final Timer timer;

    private boolean paid;
    private boolean busy;

    public CheckoutDialog(Frame owner, Navigator navigator, BookingSystem bookingSystem, BookingVO booking) {
        super(owner, "Checkout", true);
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        this.booking = booking;
        content.setBackground(Theme.BACKGROUND);
        setContentPane(content);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                leave();
            }
        });

        content.add(topBar(), BorderLayout.NORTH);
        content.add(summary(), BorderLayout.CENTER);
        content.add(actions(), BorderLayout.SOUTH);

        timer = new Timer(1000, e -> updateCountdown());
        timer.start();
        updateCountdown();

        setSize(new Dimension(620, 640));
        setLocationRelativeTo(owner);
    }

    // True once the booking has been paid in this dialog.
    public boolean isPaid() {
        return paid;
    }

    @Override
    public void dispose() {
        timer.stop();
        super.dispose();
    }

    // ----- the order before paying -----

    private JPanel topBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(49, 51, 57)), new EmptyBorder(16, 24, 16, 24)));
        top.add(label("STEP 4 OF 4 · PAYMENT", 13, MUTED, Font.BOLD), BorderLayout.WEST);
        top.add(countdown, BorderLayout.EAST);
        return top;
    }

    private JComponent summary() {
        JPanel order = new JPanel();
        order.setLayout(new BoxLayout(order, BoxLayout.Y_AXIS));
        order.setBackground(Theme.BACKGROUND);
        order.setBorder(new EmptyBorder(20, 24, 12, 24));

        order.add(label(booking.getTheaterName() + "  ·  " + booking.getAreaName(), 14, BLUE, Font.BOLD));
        order.add(Box.createVerticalStrut(8));
        order.add(label(booking.getMovieTitle(), 22, WHITE, Font.BOLD));
        if (booking.isDoubleFeature()) {
            order.add(label("+ " + booking.getSecondMovieTitle(), 18, WHITE, Font.BOLD));
        }
        order.add(Box.createVerticalStrut(6));
        order.add(label(when(booking), 14, MUTED, Font.PLAIN));
        order.add(Box.createVerticalStrut(18));

        JPanel lines = new JPanel();
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.setBackground(Theme.SURFACE);
        lines.setBorder(new EmptyBorder(14, 16, 14, 16));
        lines.setAlignmentX(Component.LEFT_ALIGNMENT);
        lines.add(label("YOUR ORDER", 12, MUTED, Font.BOLD));
        lines.add(Box.createVerticalStrut(8));
        for (String line : booking.getPriceLines()) {
            lines.add(label(line, 14, WHITE, Font.PLAIN));
            lines.add(Box.createVerticalStrut(3));
        }
        order.add(lines);
        order.add(Box.createVerticalStrut(14));
        TicketStub total = new TicketStub("ADMIT · MOVIE TICKETING", "Confirmation code "
                + booking.getConfirmationCode(), "TOTAL", UiSupport.money(booking.getTotalPriceText()));
        total.setAlignmentX(Component.LEFT_ALIGNMENT);
        total.setMaximumSize(new Dimension(Integer.MAX_VALUE, total.getPreferredSize().height));
        order.add(total);
        order.add(Box.createVerticalStrut(18));

        order.add(label("PAY WITH", 12, MUTED, Font.BOLD));
        order.add(Box.createVerticalStrut(6));
        ButtonGroup methods = new ButtonGroup();
        methods.add(card);
        methods.add(cash);
        methods.add(declined);
        order.add(card);
        order.add(cash);
        order.add(declined);

        JScrollPane scroll = new JScrollPane(order);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        return scroll;
    }

    private JPanel actions() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.BACKGROUND);
        style(release, QUIET);
        release.addActionListener(e -> cancelBooking());
        style(pay, Theme.ACCENT);
        pay.setText("Pay " + UiSupport.money(booking.getTotalPriceText()));
        pay.addActionListener(e -> pay());
        bar.add(release);
        bar.add(pay);
        return bar;
    }

    // Shows the time left on the hold; when it runs out, paying is no longer possible.
    private void updateCountdown() {
        if (paid) {
            return;
        }
        long seconds = Duration.between(LocalDateTime.now(), booking.getExpiresAt()).getSeconds();
        if (seconds <= 0) {
            timer.stop();
            countdown.setText("Hold ran out");
            countdown.setForeground(RED);
            pay.setEnabled(false);
            release.setEnabled(false);
            return;
        }
        countdown.setText("Held for " + seconds / 60 + ":" + String.format("%02d", seconds % 60));
        countdown.setForeground(seconds < 60 ? RED : WHITE);
        pay.setEnabled(!busy);
        release.setEnabled(!busy);
    }

    // ----- actions -----

    private void pay() {
        if (busy || paid) {
            return;
        }
        PaymentDTO payment = new PaymentDTO();
        payment.setCustomerId(booking.getCustomerId());
        payment.setBookingId(booking.getBookingId());
        payment.setPaymentMethod(method());
        setBusy(true);
        pay.setText("Paying…");
        MovieUiWork.run(content, () -> bookingSystem.checkout(payment), tickets -> {
            setBusy(false);
            if (tickets == null) {
                pay.setText("Pay " + UiSupport.money(booking.getTotalPriceText()));
                updateCountdown();
                return;
            }
            showTickets(tickets);
        });
    }

    // Gives the seats back at once (B02).
    private void cancelBooking() {
        if (busy) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Cancel this booking? The " + what()
                + " will be released at once.", "Cancel booking", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        MovieUiWork.run(content, () -> bookingSystem.cancelBooking(booking.getCustomerId(), booking.getBookingId()),
                status -> {
                    setBusy(false);
                    if (status == null) {
                        updateCountdown();
                        return;
                    }
                    String message = status == BookingStatus.EXPIRED
                            ? "The hold had already run out, so the " + what() + " are free again."
                            : "Booking cancelled. The " + what() + " are free again.";
                    JOptionPane.showMessageDialog(this, message);
                    dispose();
                });
    }

    // Closing the window keeps the hold; the customer can still pay in My Bookings until it runs out.
    private void leave() {
        if (busy) {
            return;
        }
        boolean stillHeld = !paid && LocalDateTime.now().isBefore(booking.getExpiresAt());
        if (stillHeld) {
            int answer = JOptionPane.showConfirmDialog(this, "Leave checkout? Your " + what()
                    + " stay on hold until " + UiSupport.time(booking.getExpiresAt())
                    + ".\nYou can still pay for them in My Bookings until then.",
                    "Leave checkout", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }

    // ----- after paying: the e-tickets -----

    private void showTickets(List<TicketVO> tickets) {
        paid = true;
        timer.stop();
        countdown.setText("Paid");
        countdown.setForeground(GREEN);
        content.removeAll();

        JPanel done = new JPanel();
        done.setLayout(new BoxLayout(done, BoxLayout.Y_AXIS));
        done.setBackground(Theme.BACKGROUND);
        done.setBorder(new EmptyBorder(20, 24, 12, 24));
        done.add(label("Payment confirmed", 22, GREEN, Font.BOLD));
        done.add(Box.createVerticalStrut(6));
        done.add(label("Confirmation code " + booking.getConfirmationCode() + "  ·  "
                + tickets.size() + (tickets.size() == 1 ? " e-ticket" : " e-tickets"), 14, MUTED, Font.PLAIN));
        done.add(Box.createVerticalStrut(16));
        for (TicketVO ticket : tickets) {
            done.add(new TicketCard(ticket));
            done.add(Box.createVerticalStrut(10));
        }
        JScrollPane scroll = new JScrollPane(done);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.BACKGROUND);
        JButton myBookings = new JButton("Go to My Bookings");
        style(myBookings, QUIET);
        myBookings.addActionListener(e -> {
            dispose();
            navigator.showMyBookings();
        });
        JButton close = new JButton("Done");
        style(close, Theme.ACCENT);
        close.addActionListener(e -> dispose());
        bar.add(myBookings);
        bar.add(close);

        content.add(topBar(), BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(bar, BorderLayout.SOUTH);
        content.revalidate();
        content.repaint();
    }

    // ----- small helpers -----

    private void setBusy(boolean busy) {
        this.busy = busy;
        pay.setEnabled(!busy);
        release.setEnabled(!busy);
    }

    private String method() {
        if (declined.isSelected()) {
            return "DECLINE";
        }
        return cash.isSelected() ? "CASH" : "CARD";
    }

    // "seats", "parking spaces" or "places", for the messages.
    private String what() {
        if (booking.getVenueType() == VenueType.DRIVE_IN) {
            return "parking spaces";
        }
        if (booking.getVenueType() == VenueType.OUTDOOR) {
            return "places";
        }
        return "seats";
    }

    private static String when(BookingVO booking) {
        String text = UiSupport.day(booking.getStartTime().toLocalDate()) + "  ·  "
                + UiSupport.time(booking.getStartTime()) + "-" + UiSupport.time(booking.getEndTime());
        if (booking.isDoubleFeature()) {
            text = text + ", then " + UiSupport.time(booking.getSecondStartTime())
                    + "-" + UiSupport.time(booking.getSecondEndTime());
        }
        return text;
    }

    private static JRadioButton choice(String text, boolean selected) {
        JRadioButton button = new JRadioButton(text, selected);
        button.setOpaque(false);
        button.setForeground(WHITE);
        button.setFont(button.getFont().deriveFont(Font.PLAIN, 14f));
        button.setFocusPainted(false);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        return button;
    }

    private static void style(JButton button, Color background) {
        button.setForeground(WHITE);
        button.setBackground(background);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(11, 18, 11, 18));
        button.setOpaque(true);
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
