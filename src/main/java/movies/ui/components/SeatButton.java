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
    // Larger than the seat drawn in it: the spare margin is the room a selected seat grows into.
    public static final Dimension SIZE = new Dimension(32, 30);
    // Margin around the seat: at rest it is drawn 26 x 24, selected 30 x 28 (about 15% larger).
    private static final int MARGIN = 3;
    private static final int SELECTED_MARGIN = 1;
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
        int margin = isSelected() ? SELECTED_MARGIN : MARGIN;
        int width = getWidth() - 2 * margin;
        int height = getHeight() - 2 * margin;
        g.setColor(fill);
        g.fillRoundRect(margin, margin, width, height, 7, 7);
        if (isSelected() || hasFocus()) {
            g.setColor(Color.WHITE);
            if (isSelected()) g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(margin, margin, width - 1, height - 1, 7, 7);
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
        // The number grows with the seat.
        g.setFont(getFont().deriveFont(Font.BOLD, isSelected() ? 12.5f : 11f));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (getWidth() - metrics.stringWidth(text)) / 2,
                (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
        g.dispose();
    }

    public SeatVO getSeat() { return seat; }
}
