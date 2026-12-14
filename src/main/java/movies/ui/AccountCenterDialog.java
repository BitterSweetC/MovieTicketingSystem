package movies.ui;

import movies.entity.vo.AccountProfile;
import movies.entity.vo.CustomerVO;
import movies.service.AccountService;
import movies.ui.components.Theme;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

final class AccountCenterDialog extends JDialog {
    private final AccountService accounts;
    private final String customerId;
    private final Consumer<CustomerVO> onChange;
    private final JTextField name = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JLabel username = new JLabel();
    private final JLabel joined = new JLabel();
    private final JLabel membership = new JLabel();
    private final DefaultListModel<String> history = new DefaultListModel<>();
    private final JButton cancel = new JButton("Cancel Preferred membership");

    AccountCenterDialog(MainFrame owner, AccountService accounts, AccountProfile profile, Consumer<CustomerVO> onChange, Runnable showBookings) {
        super(owner, "Account Center", true);
        this.accounts = accounts;
        this.customerId = profile.customer().customerId();
        this.onChange = onChange;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel page = new JPanel(new BorderLayout(8, 12));
        page.setBackground(Theme.SURFACE);
        page.setBorder(new EmptyBorder(16, 16, 16, 16));
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.setOpaque(false);
        AccountStyle.styleInput(name);
        AccountStyle.styleInput(email);
        fields.add(lightLabel("Name"));
        fields.add(name);
        fields.add(lightLabel("Email"));
        fields.add(email);
        fields.add(lightLabel("Username"));
        username.setForeground(Theme.ON_ACCENT);
        joined.setForeground(Theme.ON_ACCENT);
        membership.setForeground(Theme.ON_ACCENT);
        fields.add(username);
        fields.add(lightLabel("Joined"));
        fields.add(joined);
        fields.add(lightLabel("Membership"));
        fields.add(membership);
        page.add(fields, BorderLayout.NORTH);

        JPanel historyPanel = new JPanel(new BorderLayout(0, 4));
        historyPanel.setOpaque(false);
        historyPanel.add(lightLabel("Account change history"), BorderLayout.NORTH);
        JList<String> historyList = new JList<>(history);
        historyList.setBackground(Theme.TOOLBAR);
        historyList.setForeground(Theme.ON_ACCENT);
        historyList.setVisibleRowCount(5);
        historyPanel.add(new JScrollPane(historyList), BorderLayout.CENTER);
        page.add(historyPanel, BorderLayout.CENTER);

        JButton save = new JButton("Save changes");
        save.addActionListener(event -> saveProfile());
        JButton changePassword = new JButton("Change password");
        changePassword.addActionListener(event -> new ChangePasswordDialog(this, accounts, customerId, this::showProfile).setVisible(true));
        JButton bookings = new JButton("Booking history");
        bookings.addActionListener(event -> {
            dispose();
            showBookings.run();
        });
        cancel.addActionListener(event -> cancelMembership());
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        AccountStyle.styleButton(save, Theme.ACCENT);
        AccountStyle.styleButton(changePassword, Theme.TOOLBAR);
        AccountStyle.styleButton(bookings, Theme.TOOLBAR);
        AccountStyle.styleButton(cancel, Theme.TOOLBAR);
        for (JButton button : new JButton[]{save, changePassword, bookings, cancel}) {
            button.setPreferredSize(null);
        }
        actions.add(save);
        actions.add(changePassword);
        actions.add(bookings);
        actions.add(cancel);
        page.add(actions, BorderLayout.SOUTH);
        setContentPane(page);
        showProfile(profile);
        pack();
        setLocationRelativeTo(owner);
    }

    private static JLabel lightLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(Theme.ON_ACCENT);
        return label;
    }

    private void showProfile(AccountProfile profile) {
        name.setText(profile.customer().name());
        email.setText(profile.email());
        username.setText(profile.username());
        joined.setText(profile.joinedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        boolean preferred = profile.customer().level() == 1;
        membership.setText(preferred ? "Preferred" : "Basic");
        cancel.setVisible(preferred);
        history.clear();
        if (profile.history().isEmpty()) {
            history.addElement("No account changes yet.");
        } else {
            for (String entry : profile.history()) {
                history.addElement(entry);
            }
        }
    }

    private void saveProfile() {
        try {
            AccountProfile profile = accounts.updateProfile(customerId, name.getText(), email.getText());
            showProfile(profile);
            onChange.accept(profile.customer());
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private void cancelMembership() {
        int answer = JOptionPane.showConfirmDialog(this, "Switch to Basic and end your Preferred benefits? Your account and bookings will be kept.", "Cancel Preferred membership", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            try {
                AccountProfile profile = accounts.cancelMembership(customerId);
                showProfile(profile);
                onChange.accept(profile.customer());
            } catch (RuntimeException error) {
                showError(error);
            }
        }
    }

    private void showError(RuntimeException error) {
        JOptionPane.showMessageDialog(this, error.getMessage(), "Account Center", JOptionPane.ERROR_MESSAGE);
    }
}
