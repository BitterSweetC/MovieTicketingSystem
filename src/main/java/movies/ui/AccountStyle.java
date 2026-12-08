package movies.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicButtonUI;
import movies.ui.components.Theme;

final class AccountStyle {
    private AccountStyle() {
    }

    static void addField(JPanel fields, String label, JTextField input) {
        JPanel field = new JPanel(new BorderLayout(0, 5));
        field.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setForeground(Theme.ON_ACCENT);
        caption.setLabelFor(input);
        field.add(caption, BorderLayout.NORTH);

        styleInput(input);
        field.add(input, BorderLayout.CENTER);
        fields.add(field);
    }

    static void styleInput(JTextField input) {
        input.setBackground(Theme.TOOLBAR);
        input.setForeground(Theme.ON_ACCENT);
        input.setCaretColor(Theme.ON_ACCENT);
        input.setPreferredSize(new Dimension(320, 36));
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(89, 100, 118)),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
    }

    static void styleButton(JButton button, Color background) {
        button.setUI(new BasicButtonUI());
        button.setOpaque(true);
        button.setBackground(background);
        button.setForeground(Theme.ON_ACCENT);
        button.setFont(button.getFont().deriveFont(Font.BOLD));
        button.setPreferredSize(new Dimension(320, 36));
    }
}
