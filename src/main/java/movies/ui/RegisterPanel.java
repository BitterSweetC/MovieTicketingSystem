package movies.ui;

import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.*;
import movies.entity.dto.CustomerRegistrationDTO;
import movies.service.AccountService;

public class RegisterPanel extends JPanel {
    public RegisterPanel(AccountService accounts, Runnable showLogin) {
        setLayout(new GridLayout(0, 1, 0, 8));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JTextField name = new JTextField(24);
        JTextField email = new JTextField(24);
        JTextField username = new JTextField(24);
        JPasswordField password = new JPasswordField(24);
        JButton submit = new JButton("Create account");
        JButton back = new JButton("Back to sign in");

        add(new JLabel("Name"));
        add(name);
        add(new JLabel("Email"));
        add(email);
        add(new JLabel("Username"));
        add(username);
        add(new JLabel("Password"));
        add(password);
        add(submit);
        add(back);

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
