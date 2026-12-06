package movies.ui.components;

import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;
import movies.entity.vo.SeatVO;

import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A numbered seat; color shows its tier, with symbols for accessibility and occupancy. */
public class SeatButton extends JToggleButton {
    private static final long serialVersionUID = 1L;
    public static final Dimension SIZE = new Dimension(28, 27);
    private static final Color BASIC = new Color(60, 141, 216);
    private static final Color ENHANCED = new Color(43, 154, 148);
    private static final Color LUXURY = new Color(157, 112, 195);
    // A deeper blue than Basic seats, with a white ring, so selection remains obvious.
    private static final Color SELECTED = new Color(21, 64, 116);
    private static final Color TAKEN = new Color(60, 63, 70);

    private final transient SeatVO seat;

    public SeatButton(SeatVO seat) {
        this.seat = seat;
        setEnabled(seat.isFree());
        setPreferredSize(SIZE);
        setMinimumSize(SIZE);
        setMaximumSize(SIZE);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(seat.isFree() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        String accessibility = seat.getAccessibilityType() == AccessibilityType.NONE ? ""
                : ", " + seat.getAccessibilityType().getDisplayName();
        String description = "Seat " + seat.getLabel() + ", " + seat.getCategory().getDisplayName()
                + ", " + UiSupport.money(seat.getPriceText()) + accessibility
                + (seat.isFree() ? ", available" : ", taken");
        setToolTipText(description);
        getAccessibleContext().setAccessibleName(description);
    }

    public static Color categoryColor(SeatCategory category) {
        return switch (category) {
            case BASIC -> BASIC;
            case ENHANCED -> ENHANCED;
            case LUXURY -> LUXURY;
        };
    }

    public static Color selectedColor() { return SELECTED; }
    public static Color takenColor() { return TAKEN; }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fill = !seat.isFree() ? TAKEN : isSelected() ? SELECTED : categoryColor(seat.getCategory());
        g.setColor(fill);
        g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 3, 7, 7);
        if (isSelected() || hasFocus()) {
            g.setColor(Color.WHITE);
            if (isSelected()) g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 4, 7, 7);
        }
        String text = !seat.isFree() ? "×" : switch (seat.getAccessibilityType()) {
            case WHEELCHAIR -> "W";
            case COMPANION -> "C";
            case NONE -> Integer.toString(seat.getNumber());
        };
        Color textColor = Color.WHITE;
        if (!seat.isFree()) {
            textColor = new Color(186, 190, 198);
        } else if (isSelected()) {
            textColor = Theme.ON_ACCENT;
        }
        g.setColor(textColor);
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (getWidth() - metrics.stringWidth(text)) / 2,
                (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
        g.dispose();
    }

    public SeatVO getSeat() { return seat; }
}
