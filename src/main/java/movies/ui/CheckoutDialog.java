package movies.ui;

import movies.entity.dto.PaymentDTO;
import movies.entity.vo.BookingVO;
import movies.entity.vo.TicketVO;
import movies.service.BookingSystem;
import movies.ui.components.UiSupport;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

/** Last booking step. Payment methods are simulated by the service. */
public class CheckoutDialog extends JDialog {
    public CheckoutDialog(Frame owner, BookingSystem bookingSystem, BookingVO booking) {
        super(owner, "Checkout", true);
        setLayout(new BorderLayout(12, 12));
        add(new JLabel("Step 4 of 4 · Payment"), BorderLayout.NORTH);

        JPanel choices = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JRadioButton card = new JRadioButton("Bank card (simulated)", true);
        JRadioButton cash = new JRadioButton("Cash (simulated)");
        ButtonGroup methods = new ButtonGroup();
        methods.add(card);
        methods.add(cash);
        choices.add(card);
        choices.add(cash);
        if (booking.getTotalPriceText() != null) {
            choices.add(new JLabel("Total " + UiSupport.money(booking.getTotalPriceText())));
        }
        add(choices, BorderLayout.CENTER);

        JButton pay = new JButton("Confirm simulated payment");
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
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(pay);
        add(actions, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }
}
