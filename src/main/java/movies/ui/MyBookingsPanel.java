package movies.ui;

import movies.entity.Money;
import movies.entity.po.booking.Booking;
import movies.entity.vo.FoodOrderHistoryVO;
import movies.entity.enums.BookingStatus;
import movies.entity.vo.BookingVO;
import movies.entity.vo.CustomerVO;
import movies.entity.vo.TicketVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.TicketCard;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * My Bookings: every booking of the signed-in customer, newest first, with its status. A booking on
 * hold can be paid or cancelled here (B02); a paid one shows its e-tickets (B07) and can be cancelled
 * before the show, with a full refund for a Preferred member and half for Basic. TicketExtras adds the food and seat service
 * buttons with addExtraButton and follows the chosen e-ticket with onTicketChosen.
 */
public final class MyBookingsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color SELECTED = new Color(44, 62, 86);
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(171, 176, 186);
    private static final Color BLUE = new Color(58, 139, 216);
    private static final Color QUIET = new Color(51, 55, 63);
    private static final Color RED = new Color(239, 143, 134);
    private static final Color GREEN = new Color(96, 196, 132);
    private static final Color AMBER = new Color(232, 186, 92);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;

    private final DefaultListModel<BookingVO> bookings = new DefaultListModel<>();
    private final JList<BookingVO> bookingList = new JList<>(bookings);
    private final DefaultListModel<TicketVO> tickets = new DefaultListModel<>();
    private final JList<TicketVO> ticketList = new JList<>(tickets);
    private final JLabel message = label(" ", 14, MUTED, Font.PLAIN);
    private final JPanel foodHistory = new JPanel();
    private int foodHistoryRequest;
    private final JPanel details = new JPanel();
    private final JButton payNow = new JButton("Pay now");
    private final JButton cancel = new JButton("Cancel booking");
    private final JButton openTicket = new JButton("Open e-ticket");
    private final JPanel extraButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private transient Consumer<TicketVO> ticketListener = ticket -> { };
    private int loadRequest;

    public MyBookingsPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);
        add(topBar(), BorderLayout.NORTH);

        bookingList.setBackground(Theme.BACKGROUND);
        bookingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingList.setCellRenderer(new BookingRenderer());
        bookingList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails(bookingList.getSelectedValue());
            }
        });
        JScrollPane listScroll = new JScrollPane(bookingList);
        listScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(49, 51, 57)));
        listScroll.setPreferredSize(new Dimension(430, 600));
        listScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.getViewport().setBackground(Theme.BACKGROUND);

        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.setBackground(Theme.BACKGROUND);
        details.setBorder(new EmptyBorder(22, 26, 22, 26));

        ticketList.setBackground(Theme.BACKGROUND);
        ticketList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ticketList.setCellRenderer(new TicketRenderer());
        ticketList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openTicket();
                }
            }
        });
        ticketList.addListSelectionListener(e -> updateButtons());

        style(payNow, Theme.ACCENT);
        payNow.addActionListener(e -> payNow());
        style(cancel, QUIET);
        cancel.addActionListener(e -> cancelSelected());
        style(openTicket, QUIET);
        openTicket.addActionListener(e -> openTicket());
        extraButtons.setOpaque(false);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BACKGROUND);
        center.add(listScroll, BorderLayout.WEST);
        JScrollPane detailScroll = new JScrollPane(details);
        detailScroll.setBorder(null);
        detailScroll.getViewport().setBackground(Theme.BACKGROUND);
        detailScroll.getVerticalScrollBar().setUnitIncrement(16);
        center.add(detailScroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
        showDetails(null);
    }

    // ----- for MainFrame and TicketExtras -----

    // Reloads the bookings of the signed-in customer. Called each time the screen is shown.
    public void refresh() {
        String customerId = navigator.getCurrentCustomerId();
        bookings.clear();
        showDetails(null);
        if (customerId == null) {
            message.setText("Please sign in to see your bookings.");
            return;
        }
        message.setText("Loading your bookings…");
        int request = ++loadRequest;
        MovieUiWork.run(this, () -> bookingSystem.findBookingsByCustomerId(customerId), list -> {
            if (request != loadRequest) {
                return;
            }
            if (list == null) {
                message.setText("Could not load your bookings.");
                return;
            }
            for (BookingVO booking : list) {
                bookings.addElement(booking);
            }
            message.setText(list.isEmpty() ? "You have no bookings yet." : list.size() == 1 ? "1 booking" : list.size() + " bookings");
            if (!list.isEmpty()) {
                bookingList.setSelectedIndex(0);
            }
        });
    }

    // The booking chosen on the left, or null.
    public BookingVO getSelectedBooking() {
        return bookingList.getSelectedValue();
    }

    // The e-ticket chosen in the details, or null.
    public TicketVO getSelectedTicket() {
        return ticketList.getSelectedValue();
    }

    // Adds a button under the booking details (for example "Order food" or "Request service").
    public void addExtraButton(JButton button) {
        style(button, QUIET);
        extraButtons.add(button);
        extraButtons.revalidate();
    }

    // Tells the listener, now and after every change, which e-ticket of a paid booking is chosen (or null).
    public void onTicketChosen(Consumer<TicketVO> listener) {
        ticketListener = listener;
        updateButtons();
    }

    // ----- layout -----

    private JPanel topBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(49, 51, 57)), new EmptyBorder(18, 28, 18, 28)));
        JButton back = new JButton("←  Back to movies");
        back.setForeground(WHITE);
        back.setFont(back.getFont().deriveFont(Font.BOLD, 14f));
        back.setContentAreaFilled(false);
        back.setFocusPainted(false);
        back.setBorder(null);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> navigator.showBrowse());
        top.add(back, BorderLayout.WEST);

        JPanel middle = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        middle.setOpaque(false);
        middle.add(label("My Bookings", 20, WHITE, Font.BOLD));
        middle.add(message);
        top.add(middle, BorderLayout.CENTER);

        JButton reload = new JButton("Refresh");
        style(reload, QUIET);
        reload.addActionListener(e -> refresh());
        top.add(reload, BorderLayout.EAST);
        return top;
    }

    // Fills the right side with the chosen booking: what, when, status, prices, actions and tickets.
    private void showDetails(BookingVO booking) {
        details.removeAll();
        foodHistoryRequest++;
        tickets.clear();
        if (booking == null) {
            details.add(label("Choose a booking on the left.", 15, MUTED, Font.PLAIN));
            updateButtons();
            details.revalidate();
            details.repaint();
            return;
        }
        details.add(label(booking.getTheaterName() + "  ·  " + booking.getAreaName(), 14, BLUE, Font.BOLD));
        details.add(label(booking.getTheaterAddress(), 12, MUTED, Font.PLAIN));
        details.add(Box.createVerticalStrut(10));
        details.add(label(booking.getMovieTitle(), 22, WHITE, Font.BOLD));
        if (booking.isDoubleFeature()) {
            details.add(label("+ " + booking.getSecondMovieTitle(), 18, WHITE, Font.BOLD));
        }
        details.add(Box.createVerticalStrut(4));
        details.add(label(when(booking), 14, MUTED, Font.PLAIN));
        details.add(Box.createVerticalStrut(12));
        JLabel status = label(statusText(booking), 15, statusColor(booking), Font.BOLD);
        details.add(status);
        details.add(label("Confirmation code " + booking.getConfirmationCode(), 13, MUTED, Font.PLAIN));
        Integer purchaseMemberLevel = booking.getPurchaseMemberLevel();
        if (purchaseMemberLevel != null) {
            String membership = purchaseMemberLevel == 1 ? "Preferred" : "Basic";
            details.add(label("Membership at purchase: " + membership, 13, MUTED, Font.PLAIN));
        }
        details.add(Box.createVerticalStrut(14));

        JPanel lines = new JPanel();
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.setBackground(Theme.SURFACE);
        lines.setBorder(new EmptyBorder(12, 14, 12, 14));
        lines.setAlignmentX(Component.LEFT_ALIGNMENT);
        lines.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40 + 22 * (booking.getPriceLines().size() + 1)));
        for (String line : booking.getPriceLines()) {
            lines.add(label(line, 14, WHITE, Font.PLAIN));
        }
        lines.add(Box.createVerticalStrut(6));
        lines.add(label("Total  " + UiSupport.money(booking.getTotalPriceText()), 17, WHITE, Font.BOLD));
        details.add(lines);
        details.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(payNow);
        buttons.add(cancel);
        buttons.add(openTicket);
        buttons.add(extraButtons);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttons.getPreferredSize().height));
        details.add(buttons);
        details.add(Box.createVerticalStrut(16));

        if (booking.getTickets().isEmpty()) {
            String none = booking.getStatus() == BookingStatus.RESERVED ? "Your e-tickets appear here after you pay." : "This booking has no tickets.";
            details.add(label(none, 13, MUTED, Font.PLAIN));
        } else {
            details.add(label("E-TICKETS · double-click one to open it", 12, MUTED, Font.BOLD));
            details.add(Box.createVerticalStrut(6));
            for (TicketVO ticket : booking.getTickets()) {
                tickets.addElement(ticket);
            }
            ticketList.setAlignmentX(Component.LEFT_ALIGNMENT);
            ticketList.setMaximumSize(new Dimension(Integer.MAX_VALUE, ticketList.getPreferredSize().height));
            ticketList.setSelectedIndex(0);
            details.add(ticketList);
        }
        foodHistory.setLayout(new BoxLayout(foodHistory, BoxLayout.Y_AXIS));
        foodHistory.setOpaque(false);
        foodHistory.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(foodHistory);
        refreshFoodHistory();
        details.add(Box.createVerticalGlue());
        updateButtons();
        details.revalidate();
        details.repaint();
    }

    void refreshFoodHistory() {
        BookingVO booking = bookingList.getSelectedValue();
        String customerId = navigator.getCurrentCustomerId();
        int request = ++foodHistoryRequest;
        foodHistory.removeAll();
        foodHistory.revalidate();
        foodHistory.repaint();
        if (booking == null || customerId == null) {
            return;
        }
        MovieUiWork.run(foodHistory,
                () -> bookingSystem.findFoodOrders(customerId, booking.getBookingId()), orders -> {
                    if (request != foodHistoryRequest || orders == null || orders.isEmpty()) {
                        return;
                    }
                    foodHistory.add(Box.createVerticalStrut(18));
                    foodHistory.add(label("Food orders", 17, WHITE, Font.BOLD));
                    for (FoodOrderHistoryVO order : orders) {
                        foodHistory.add(Box.createVerticalStrut(8));
                        for (String item : order.items().split("\n")) {
                            foodHistory.add(label(item, 14, WHITE, Font.PLAIN));
                        }
                        if (order.preferredDiscount() != null) {
                            foodHistory.add(label("Preferred member discount (5%): −$" + order.preferredDiscount(),
                                    14, MUTED, Font.PLAIN));
                        }
                        foodHistory.add(label("Food total  $" + order.total(), 14, WHITE, Font.BOLD));
                        foodHistory.add(label(order.fulfillment(), 14, MUTED, Font.PLAIN));
                        foodHistory.add(label("Payment reference " + order.paymentReference(), 12, MUTED, Font.PLAIN));
                        if (order.isRefunded()) {
                            foodHistory.add(label("Refunded in full · " + order.refundReference(), 12, GREEN, Font.PLAIN));
                        }
                    }
                    foodHistory.revalidate();
                    foodHistory.repaint();
                });
    }

    private void updateButtons() {
        BookingVO booking = bookingList.getSelectedValue();
        payNow.setVisible(booking != null && booking.isPayable());
        cancel.setVisible(booking != null && booking.isCancellable());
        openTicket.setVisible(booking != null && !booking.getTickets().isEmpty());
        openTicket.setEnabled(ticketList.getSelectedValue() != null);
        boolean paid = booking != null && booking.getStatus() == BookingStatus.CONFIRMED;
        ticketListener.accept(paid ? ticketList.getSelectedValue() : null);
    }

    // ----- actions -----

    // Opens checkout for a booking that is still on hold, then reloads the list.
    private void payNow() {
        BookingVO booking = bookingList.getSelectedValue();
        if (booking == null || !booking.isPayable()) {
            return;
        }
        navigator.showCheckout(booking);
        refresh();
    }

    // The customer and the food still to refund, read together before a paid booking is cancelled.
    private static final class CancelInfo {
        private final CustomerVO customer;
        private final Money food;

        public CancelInfo(CustomerVO customer, Money food) {
            this.customer = customer;
            this.food = food;
        }

        public CustomerVO customer() { return customer; }
        public Money food() { return food; }
    }

    // Cancels the chosen booking: a hold at once, a paid booking with a refund (full for Preferred, half for Basic).
    // Food ordered for a paid booking is always refunded in full.
    private void cancelSelected() {
        BookingVO booking = bookingList.getSelectedValue();
        if (booking == null) {
            return;
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            confirmCancel(booking, "Cancel this booking? What it holds is released at once.", null);
            return;
        }
        MovieUiWork.run(this, () -> new CancelInfo(bookingSystem.getCustomer(booking.getCustomerId()),
                foodToRefund(bookingSystem.findFoodOrders(booking.getCustomerId(), booking.getBookingId()))), info -> {
            if (info == null || info.customer() == null) {
                return;
            }
            String refund = UiSupport.money(Booking.refundFor(Money.of(booking.getTotalPriceText()), info.customer().level()).toString());
            String food = info.food().compareTo(Money.ZERO) > 0
                    ? "\nYour food order (" + UiSupport.money(info.food().getAmount()) + ") is refunded in full." : "";
            if (info.customer().level() == 1) {
                confirmCancel(booking, "Do you confirm that you want to cancel this booking?" + food, "Congratulations, you get a full refund of " + refund + "." + food);
            } else {
                confirmCancel(booking, "As a Basic customer you only get " + Booking.BASIC_REFUND_PERCENT + "% back on the tickets (" + refund + ")." + food + "\nIf you upgrade to Preferred, you get a full refund.\nDo you still want to cancel this paid booking?", "Booking cancelled. " + refund + " will be refunded for the tickets." + food);
            }
        });
    }

    // The total of the food orders that are not refunded yet.
    private static Money foodToRefund(List<FoodOrderHistoryVO> orders) {
        Money total = Money.ZERO;
        for (FoodOrderHistoryVO order : orders) {
            if (!order.isRefunded()) {
                total = total.plus(order.total());
            }
        }
        return total;
    }

    // Asks once, then cancels. paidDone is the message after a paid booking is cancelled, or null for a hold.
    private void confirmCancel(BookingVO booking, String question, String paidDone) {
        int answer = JOptionPane.showConfirmDialog(this, question, "Cancel booking", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        MovieUiWork.run(this, () -> bookingSystem.cancelBooking(booking.getCustomerId(), booking.getBookingId()), status -> {
            if (status == null) {
                return;
            }
            String done = "Booking cancelled.";
            if (status == BookingStatus.EXPIRED) {
                done = "The hold had already run out.";
            } else if (paidDone != null) {
                done = paidDone;
            }
            JOptionPane.showMessageDialog(this, done);
            refresh();
        });
    }

    // Shows the chosen ticket as a full e-ticket, read fresh from the system.
    private void openTicket() {
        TicketVO chosen = ticketList.getSelectedValue();
        if (chosen == null) {
            return;
        }
        MovieUiWork.run(this, () -> bookingSystem.getTicketDetails(chosen.getTicketId()), ticket -> {
            if (ticket == null) {
                return;
            }
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "E-ticket");
            dialog.setModal(true);
            JPanel holder = new JPanel(new BorderLayout());
            holder.setBackground(Theme.BACKGROUND);
            holder.setBorder(new EmptyBorder(20, 20, 20, 20));
            holder.add(new TicketCard(ticket), BorderLayout.CENTER);
            dialog.setContentPane(holder);
            dialog.pack();
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        });
    }

    // ----- text -----

    private static String statusText(BookingVO booking) {
        switch (booking.getStatus()) {
            case RESERVED:
                if (booking.isPayable()) {
                    return "On hold until " + UiSupport.time(booking.getExpiresAt()) + " · not paid yet";
                }
                return "Hold ran out · not paid";
            case CONFIRMED:
                return "Paid";
            case CANCELLED:
                return booking.isRefunded() ? "Cancelled · refunded" : "Cancelled";
            default:
                return "Expired · not paid in time";
        }
    }

    private static Color statusColor(BookingVO booking) {
        switch (booking.getStatus()) {
            case RESERVED:
                return booking.isPayable() ? AMBER : MUTED;
            case CONFIRMED:
                return GREEN;
            case CANCELLED:
                return RED;
            default:
                return MUTED;
        }
    }

    private static String when(BookingVO booking) {
        String text = UiSupport.day(booking.getStartTime().toLocalDate()) + "  ·  " + UiSupport.time(booking.getStartTime()) + "-" + UiSupport.time(booking.getEndTime());
        if (booking.isDoubleFeature()) {
            text = text + ", then " + UiSupport.time(booking.getSecondStartTime()) + "-" + UiSupport.time(booking.getSecondEndTime());
        }
        return text;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void style(JButton button, Color background) {
        button.setForeground(WHITE);
        button.setBackground(background);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(9, 15, 9, 15));
        button.setOpaque(true);
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    // ----- how the two lists draw their rows -----

    // One booking on the left: movie, theater and time, then status, total and code.
    private static final class BookingRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            BookingVO booking = (BookingVO) value;
            String movies = escape(booking.getMovieTitle()) + (booking.isDoubleFeature() ? " + " + escape(booking.getSecondMovieTitle()) : "");
            String color = String.format("#%06x", statusColor(booking).getRGB() & 0xFFFFFF);
            setText("<html><div style='width:330px'><b style='font-size:12px'>" + movies + "</b><br>" + "<span style='color:#abb0ba'>" + escape(booking.getTheaterName()) + " · " + UiSupport.day(booking.getStartTime().toLocalDate()) + " " + UiSupport.time(booking.getStartTime()) + "</span><br>" + "<span style='color:" + color + "'>" + statusText(booking) + "</span>" + "<span style='color:#abb0ba'> · " + UiSupport.money(booking.getTotalPriceText()) + " · " + booking.getConfirmationCode() + "</span></div></html>");
            setForeground(WHITE);
            setBackground(isSelected ? SELECTED : Theme.BACKGROUND);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(40, 42, 48)), new EmptyBorder(10, 16, 10, 12)));
            return this;
        }
    }

    // One e-ticket in the details: where it admits and its ticket number.
    private static final class TicketRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            TicketVO ticket = (TicketVO) value;
            String category = ticket.getSeatCategory() == null ? "" : " (" + ticket.getSeatCategory().getDisplayName() + ")";
            setText("<html><b>" + escape(ticket.getLocationLabel()) + "</b>" + category + "<span style='color:#abb0ba'>  ·  " + escape(ticket.getTicketId()) + "</span></html>");
            setForeground(WHITE);
            setBackground(isSelected ? SELECTED : Theme.SURFACE);
            setBorder(new EmptyBorder(7, 12, 7, 12));
            return this;
        }
    }
}
