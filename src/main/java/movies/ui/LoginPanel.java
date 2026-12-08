package movies.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import movies.ui.components.Theme;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import movies.entity.dto.LoginDTO;
import movies.entity.vo.CustomerVO;
import movies.exception.DataAccessException;
import movies.service.AccountService;

public class LoginPanel extends JPanel {
    public LoginPanel(AccountService accounts, Consumer<CustomerVO> signedIn, Runnable showRegister) {
        setLayout(new GridBagLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JTextField login = new JTextField(24);
        JPasswordField password = new JPasswordField(24);
        JButton submit = new JButton("Sign in");
        JButton register = new JButton("Create account");

        JPanel card = new JPanel(new BorderLayout(0, 22));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        JLabel title = new JLabel("Sign in");
        title.setForeground(Theme.ON_ACCENT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        card.add(title, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 12));
        fields.setOpaque(false);
        AccountStyle.addField(fields, "Email or username", login);
        AccountStyle.addField(fields, "Password", password);
        card.add(fields, BorderLayout.CENTER);

        AccountStyle.styleButton(submit, Theme.ACCENT);
        AccountStyle.styleButton(register, Theme.TOOLBAR);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(submit);
        actions.add(register);
        card.add(actions, BorderLayout.SOUTH);
        add(card);
        register.addActionListener(event -> {
            password.setText("");
            showRegister.run();
        });
        submit.addActionListener(event -> {
            String identifier = login.getText().strip();
            char[] secret = password.getPassword();
            password.setText("");
            if (identifier.isEmpty() || secret.length == 0) {
                Arrays.fill(secret, (char) 0);
                JOptionPane.showMessageDialog(this, "Enter your email or username and password.");
                return;
            }
            submitAccountRequest(this, submit, register, secret,
                    () -> accounts.login(new LoginDTO(identifier, secret)), signedIn);
        });
    }

    static void submitAccountRequest(JPanel panel, JButton submit, JButton back, char[] secret,
                                     Supplier<CustomerVO> request, Consumer<CustomerVO> success) {
        submit.setEnabled(false);
        back.setEnabled(false);
        new SwingWorker<CustomerVO, Void>() {
            @Override
            protected CustomerVO doInBackground() {
                try {
                    return request.get();
                } finally {
                    Arrays.fill(secret, (char) 0);
                }
            }

            @Override
            protected void done() {
                submit.setEnabled(true);
                back.setEnabled(true);
                try {
                    success.accept(get());
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    Throwable cause = error.getCause();
                    String message = cause instanceof IllegalArgumentException || cause instanceof DataAccessException
                            ? cause.getMessage() : "The account request could not be completed.";
                    JOptionPane.showMessageDialog(panel, message, "Account", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
