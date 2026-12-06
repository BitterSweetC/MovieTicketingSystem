package movies.ui;

import movies.entity.dto.PaymentDTO;
import movies.entity.vo.BookingVO;
import movies.entity.vo.TicketVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.TicketStub;
import movies.ui.components.UiSupport;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.util.List;

/** Last booking step. Payment methods are simulated by the service. */
public class CheckoutDialog extends JDialog {

    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(178, 183, 193);

    public CheckoutDialog(Frame owner, BookingSystem bookingSystem, BookingVO booking) {
        super(owner, "Checkout", true);
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(new EmptyBorder(22, 24, 20, 24));
        setContentPane(page);

        JLabel step = new JLabel("STEP 4 OF 4 · PAYMENT");
        step.setForeground(MUTED);
        step.setFont(step.getFont().deriveFont(Font.BOLD, 12f));
        page.add(step, BorderLayout.NORTH);

        String total = booking.getTotalPriceText() == null ? "—" : UiSupport.money(booking.getTotalPriceText());
        JPanel middle = new JPanel(new BorderLayout(0, 16));
        middle.setOpaque(false);
        middle.add(new TicketStub("ADMIT · MOVIE TICKETING", "Booking " + booking.getBookingId(), "TOTAL", total),
                BorderLayout.NORTH);

        JPanel choices = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        choices.setOpaque(false);
        JRadioButton card = paymentChoice("Bank card (simulated)", true);
        JRadioButton cash = paymentChoice("Cash (simulated)", false);
        ButtonGroup methods = new ButtonGroup();
        methods.add(card);
        methods.add(cash);
        choices.add(card);
        choices.add(cash);
        middle.add(choices, BorderLayout.CENTER);
        page.add(middle, BorderLayout.CENTER);

        JButton pay = new JButton("Confirm simulated payment");
        pay.setForeground(Theme.ON_ACCENT);
        pay.setBackground(Theme.ACCENT);
        // Without this the macOS look and feel ignores the background and draws only the text.
        pay.setOpaque(true);
        pay.setBorderPainted(false);
        pay.setFocusPainted(false);
        pay.setFont(pay.getFont().deriveFont(Font.BOLD, 14f));
        pay.setBorder(new EmptyBorder(11, 20, 11, 20));
        pay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pay.addActionListener(e -> {
            PaymentDTO request = new PaymentDTO();
            request.setBookingId(booking.getBookingId());
            request.setPaymentMethod(card.isSelected() ? "CARD" : "CASH");
            List<TicketVO> tickets = UiSupport.call(this, () -> bookingSystem.checkout(request));
            if (tickets != null) {
                JOptionPane.showMessageDialog(this, "Payment confirmed. " + tickets.size() + " ticket(s) issued.");
                dispose();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(pay);
        page.add(actions, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private static JRadioButton paymentChoice(String text, boolean selected) {
        JRadioButton choice = new JRadioButton(text, selected);
        choice.setOpaque(false);
        choice.setForeground(WHITE);
        choice.setFont(choice.getFont().deriveFont(Font.PLAIN, 14f));
        choice.setBorder(new EmptyBorder(0, 0, 0, 22));
        return choice;
    }
}
