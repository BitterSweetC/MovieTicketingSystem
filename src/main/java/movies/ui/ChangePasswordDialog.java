package movies.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import movies.entity.vo.AccountProfile;
import movies.service.AccountService;
import movies.ui.components.Theme;

// Opened from the Account Center: the current password once and the new password twice.
final class ChangePasswordDialog extends JDialog {
    private final AccountService accounts;
    private final String customerId;
    private final Consumer<AccountProfile> onChanged;
    private final JPasswordField currentPassword = new JPasswordField(24);
    private final JPasswordField newPassword = new JPasswordField(24);
    private final JPasswordField confirmPassword = new JPasswordField(24);

    ChangePasswordDialog(Dialog owner, AccountService accounts, String customerId, Consumer<AccountProfile> onChanged) {
        super(owner, "Change password", true);
        this.accounts = accounts;
        this.customerId = customerId;
        this.onChanged = onChanged;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 12));
        fields.setOpaque(false);
        AccountStyle.addField(fields, "Current password", currentPassword);
        AccountStyle.addField(fields, "New password", newPassword);
        AccountStyle.addField(fields, "Confirm new password", confirmPassword);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dispose());
        JButton change = new JButton("Change password");
        change.addActionListener(event -> changePassword());
        AccountStyle.styleButton(cancel, Theme.TOOLBAR);
        AccountStyle.styleButton(change, Theme.ACCENT);
        cancel.setPreferredSize(null);
        change.setPreferredSize(null);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(change);

        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(Theme.SURFACE);
        page.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));
        page.add(fields, BorderLayout.CENTER);
        page.add(actions, BorderLayout.SOUTH);
        setContentPane(page);
        pack();
        setLocationRelativeTo(owner);
    }

    private void changePassword() {
        try {
            AccountProfile profile = accounts.changePassword(customerId, currentPassword.getPassword(), newPassword.getPassword(), confirmPassword.getPassword());
            onChanged.accept(profile);
            JOptionPane.showMessageDialog(this, "Your password has been changed.");
            dispose();
        } catch (RuntimeException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Change password", JOptionPane.ERROR_MESSAGE);
        }
    }
}
