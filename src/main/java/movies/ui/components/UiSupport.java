package movies.ui.components;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Supplier;

// Formatting and error handling shared by the screens.
public final class UiSupport {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private UiSupport() {
    }

    // "12.5" -> "$12.50".
    public static String money(String plain) {
        return money(new BigDecimal(plain));
    }

    public static String money(BigDecimal amount) {
        return "$" + amount.setScale(2).toPlainString();
    }

    public static String day(LocalDate date) {
        return DAY.format(date);
    }

    public static String time(LocalDateTime t) {
        return TIME.format(t);
    }

    // Shows the message of a failed call.
    public static void showError(Component parent, RuntimeException e) {
        String message = e.getMessage() == null || e.getMessage().isBlank()
                ? "Something went wrong: " + e.getClass().getSimpleName() : e.getMessage();
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // Runs a service call; on failure shows the message and returns null.
    public static <T> T call(Component parent, Supplier<T> work) {
        try {
            return work.get();
        } catch (RuntimeException e) {
            showError(parent, e);
            return null;
        }
    }
}
