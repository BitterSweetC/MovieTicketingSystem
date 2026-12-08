package movies.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.*;
import movies.ui.components.Theme;
import movies.entity.dto.CustomerRegistrationDTO;
import movies.service.AccountService;

public class RegisterPanel extends JPanel {
    public RegisterPanel(AccountService accounts, Runnable showLogin) {
        setLayout(new GridBagLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel(new BorderLayout(0, 22));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 63, 75)),
                BorderFactory.createEmptyBorder(28, 32, 28, 32)));
        add(card);

        JLabel title = new JLabel("Create your account");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(Theme.ON_ACCENT);
        card.add(title, BorderLayout.NORTH);

        JTextField name = new JTextField(24);
        JTextField email = new JTextField(24);
        JTextField username = new JTextField(24);
        JPasswordField password = new JPasswordField(24);
        JButton submit = new JButton("Create account");
        JButton back = new JButton("Back to sign in");

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 12));
        fields.setOpaque(false);
        AccountStyle.addField(fields, "Name", name);
        AccountStyle.addField(fields, "Email", email);
        AccountStyle.addField(fields, "Username", username);
        AccountStyle.addField(fields, "Password", password);
        card.add(fields, BorderLayout.CENTER);

        AccountStyle.styleButton(submit, Theme.ACCENT);
        AccountStyle.styleButton(back, Theme.TOOLBAR);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(submit);
        actions.add(back);
        card.add(actions, BorderLayout.SOUTH);

        back.addActionListener(event -> {
            password.setText("");
            showLogin.run();
        });
        submit.addActionListener(event -> {
            String fullName = name.getText().strip();
            String emailAddress = email.getText().strip();
            String userName = username.getText().strip();
            char[] secret = password.getPassword();
            password.setText("");
            if (fullName.isEmpty() || emailAddress.isEmpty() || userName.isEmpty() || secret.length == 0) {
                Arrays.fill(secret, (char) 0);
                JOptionPane.showMessageDialog(this, "Please fill in all four fields.");
                return;
            }
            LoginPanel.submitAccountRequest(this, submit, back, secret,
                    () -> accounts.register(new CustomerRegistrationDTO(fullName, emailAddress, userName, secret)),
                    customer -> {
                        name.setText("");
                        email.setText("");
                        username.setText("");
                        JOptionPane.showMessageDialog(this, "Account created. You can now sign in.");
                        showLogin.run();
                    });
        });
    }
}
