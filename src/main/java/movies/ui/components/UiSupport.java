package movies.ui.components;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Supplier;

// Formatting, error handling and the building blocks shared by the screens.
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
        String message = e.getMessage() == null || e.getMessage().isBlank() ? "Something went wrong: " + e.getClass().getSimpleName() : e.getMessage();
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

    public static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        return label;
    }

    // A label that wraps long text at the given width. Swing draws 1 CSS px as 1.3 screen px, so 460 is about 600 on screen.
    public static JLabel wrapped(String text, int width, int size, Color color, int style) {
        String safe = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return label("<html><body style='width: " + width + "px'>" + safe + "</body></html>", size, color, style);
    }

    // A flat button filled with one color.
    public static JButton button(String text, Color fill) {
        JButton button = new JButton(text);
        button.setBackground(fill);
        button.setForeground(Theme.TEXT);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(11, 16, 11, 16));
        // A disabled button turns gray, whatever its color.
        button.addPropertyChangeListener("enabled", e -> button.setBackground(button.isEnabled() ? fill : new Color(53, 57, 63)));
        return button;
    }

    // Parts side by side, left aligned, with a gap between them. The row is as tall as its tallest part.
    public static Box row(int gap, Component... parts) {
        Box row = Box.createHorizontalBox();
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component part : parts) {
            if (row.getComponentCount() > 0) row.add(Box.createRigidArea(new Dimension(gap, 0)));
            row.add(part);
        }
        return row;
    }

    // The bar across the top of a screen, with a link back to the screen before it.
    public static JPanel backBar(String text, Runnable back) {
        JButton link = new JButton("←  " + text);
        link.setForeground(Theme.TEXT);
        link.setFont(link.getFont().deriveFont(Font.BOLD, 14f));
        link.setContentAreaFilled(false);
        link.setFocusPainted(false);
        link.setBorder(null);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addActionListener(e -> back.run());
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.TOOLBAR);
        bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(47, 49, 54)), new EmptyBorder(18, 28, 18, 28)));
        bar.add(link, BorderLayout.WEST);
        return bar;
    }

    // Makes a part keep one size in any layout; a label or button on its own sizes itself to its text.
    public static void fixSize(JComponent part, int width, int height) {
        Dimension size = new Dimension(width, height);
        part.setMinimumSize(size);
        part.setPreferredSize(size);
        part.setMaximumSize(size);
    }

    // A box in the surface color that stacks its parts from the top, as wide as its container allows.
    public static JPanel card() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(new EmptyBorder(20, 24, 22, 24));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return card;
    }

    // A scroll pane without a border, with thin dark scroll bars. The view sits at the top and keeps its own height, so a short page is not stretched to fill the window.
    public static JScrollPane scroll(Component view) {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(view, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        darkScrollBar(scroll.getVerticalScrollBar());
        darkScrollBar(scroll.getHorizontalScrollBar());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        return scroll;
    }

    // A row that scrolls sideways instead of widening the page.
    public static JScrollPane strip(JComponent row) {
        JScrollPane strip = scroll(row);
        strip.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        strip.setPreferredSize(new Dimension(1, row.getPreferredSize().height + strip.getHorizontalScrollBar().getPreferredSize().height + 6));
        strip.setAlignmentX(Component.LEFT_ALIGNMENT);
        return strip;
    }

    private static void darkScrollBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                super.configureScrollBarColors();
                thumbColor = new Color(112, 116, 126);
                thumbHighlightColor = thumbColor;
                thumbLightShadowColor = thumbColor;
                thumbDarkShadowColor = thumbColor;
                trackColor = Theme.BACKGROUND;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return noArrow();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return noArrow();
            }
        });
        bar.setPreferredSize(bar.getOrientation() == JScrollBar.HORIZONTAL ? new Dimension(0, 10) : new Dimension(10, 0));
    }

    private static JButton noArrow() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        return button;
    }

    // file: a name in src/main/resources/posters; a blank or unknown name shows a "No poster" box.
    public static JLabel poster(String file, int width, int height) {
        JLabel poster = new JLabel("No poster available", JLabel.CENTER);
        poster.setOpaque(true);
        poster.setBackground(new Color(47, 49, 55));
        poster.setForeground(Theme.MUTED);
        fixSize(poster, width, height);
        poster.setAlignmentX(Component.LEFT_ALIGNMENT);
        URL url = file == null || file.isBlank() ? null : UiSupport.class.getResource("/posters/" + file);
        Image image = url == null ? null : new ImageIcon(url).getImage();
        if (image != null && image.getWidth(null) > 0 && image.getHeight(null) > 0) {
            poster.setIcon(new ImageIcon(fillFrame(image, width, height)));
            poster.setText("");
        }
        return poster;
    }

    // Scales the image to cover the whole frame and trims what overflows, centred.
    private static BufferedImage fillFrame(Image image, int width, int height) {
        double scale = Math.max((double) width / image.getWidth(null), (double) height / image.getHeight(null));
        int drawWidth = Math.max(1, (int) Math.ceil(image.getWidth(null) * scale));
        int drawHeight = Math.max(1, (int) Math.ceil(image.getHeight(null) * scale));
        // ImageIcon waits until the scaled image is fully loaded, so drawImage below draws all of it.
        Image scaled = new ImageIcon(image.getScaledInstance(drawWidth, drawHeight, Image.SCALE_SMOOTH)).getImage();
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        g.drawImage(scaled, (width - drawWidth) / 2, (height - drawHeight) / 2, null);
        g.dispose();
        return frame;
    }
}
