package movies.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicComboBoxUI;
import movies.ui.components.Theme;
import movies.entity.dto.PaymentDTO;
import movies.entity.vo.CustomerVO;
import movies.service.BookingSystem;
import movies.service.impl.MemberServices;

public class UpgradeDialog extends JDialog {
    public UpgradeDialog(Frame owner, BookingSystem bookings, String customerId,
                         Consumer<CustomerVO> onUpgraded) {
        super(owner, "Upgrade to Preferred", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel details = new JPanel(new GridLayout(0, 1, 0, 8));
        details.setOpaque(false);
        details.add(new JLabel("One-time upgrade fee: $" + MemberServices.UPGRADE_FEE));
        details.add(new JLabel("Book eligible showtimes 24 hours earlier"));
        details.add(new JLabel("Cancel eligible paid bookings for a full refund"));
        JComboBox<String> method = new JComboBox<>(new String[]{"Approve simulated payment", "Decline simulated payment"});
        for (java.awt.Component detail : details.getComponents()) {
            detail.setForeground(Theme.ON_ACCENT);
        }
        method.setUI(new BasicComboBoxUI());
        method.setBackground(Theme.TOOLBAR);
        method.setForeground(Theme.ON_ACCENT);
        details.add(method);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dispose());
        JButton buy = new JButton("Buy upgrade");
        buy.addActionListener(event -> {
            PaymentDTO payment = new PaymentDTO();
            payment.setPaymentMethod(method.getSelectedIndex() == 0 ? "CARD" : "DECLINE");
            buy.setEnabled(false);
            cancel.setEnabled(false);
            method.setEnabled(false);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            new SwingWorker<CustomerVO, Void>() {
                @Override
                protected CustomerVO doInBackground() {
                    return bookings.purchaseUpgrade(customerId, payment);
                }

                @Override
                protected void done() {
                    buy.setEnabled(true);
                    cancel.setEnabled(true);
                    method.setEnabled(true);
                    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    try {
                        onUpgraded.accept(get());
                        JOptionPane.showMessageDialog(UpgradeDialog.this, "You are now a Preferred member.");
                        dispose();
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        JOptionPane.showMessageDialog(UpgradeDialog.this, error.getCause().getMessage(),
                                "Upgrade could not be completed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        AccountStyle.styleButton(cancel, Theme.TOOLBAR);
        AccountStyle.styleButton(buy, Theme.ACCENT);
        cancel.setPreferredSize(null);
        buy.setPreferredSize(null);
        buttons.add(cancel);
        buttons.add(buy);
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(Theme.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE, 2),
                BorderFactory.createEmptyBorder(20, 24, 16, 24)));
        content.add(details, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }
}
