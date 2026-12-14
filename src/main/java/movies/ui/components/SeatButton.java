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

/** a numbered seat; color shows its tier, with symbols for accessibility and occupancy */
public class SeatButton extends JToggleButton {
    private static final long serialVersionUID = 1L;
    // larger than the seat drawn in it: the spare margin is the room a selected seat grows into
    public static final Dimension SIZE = new Dimension(32, 30);
    // a deeper blue than Basic seats, with a white ring, so selection remains obvious
    public static final Color SELECTED = new Color(21, 64, 116);
    public static final Color TAKEN = new Color(60, 63, 70);

    private final transient SeatVO seat;

    public SeatButton(SeatVO seat) {
        this.seat = seat;
        setEnabled(seat.isFree());
        UiSupport.fixSize(this, SIZE.width, SIZE.height);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(seat.isFree() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        String description = "Seat " + seat.getLabel() + ", " + seat.getCategory().getDisplayName() + ", " + UiSupport.money(seat.getPriceText());
        if (seat.getAccessibilityType() != AccessibilityType.NONE) description += ", " + seat.getAccessibilityType().getDisplayName();
        description += seat.isFree() ? ", available" : ", taken";
        setToolTipText(description);
        getAccessibleContext().setAccessibleName(description);
    }

    public SeatVO getSeat() { return seat; }

    public static Color categoryColor(SeatCategory category) {
        switch (category) {
            case BASIC: return new Color(60, 141, 216);
            case ENHANCED: return new Color(43, 154, 148);
            case LUXURY: return new Color(157, 112, 195);
            default: throw new IllegalArgumentException("Unknown value: " + category);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        // start with how a free seat looks, then let "selected" and "taken" change it. Taken wins
        Color fill = categoryColor(seat.getCategory());
        Color textColor = Color.WHITE;
        String text;
        switch (seat.getAccessibilityType()) {
            case WHEELCHAIR: text = "W"; break;
            case COMPANION: text = "C"; break;
            default: text = Integer.toString(seat.getNumber());
        }
        if (isSelected()) {
            fill = SELECTED;
            textColor = Theme.ON_ACCENT;
        }
        if (!seat.isFree()) {
            fill = TAKEN;
            textColor = new Color(186, 190, 198);
            text = "×";
        }
        // a 3 px margin draws the seat 26 x 24; a selected seat uses 1 px, so it grows to 30 x 28
        int margin = isSelected() ? 1 : 3;
        int width = getWidth() - 2 * margin;
        int height = getHeight() - 2 * margin;

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(margin, margin, width, height, 7, 7);
        if (isSelected() || hasFocus()) {
            g.setColor(Color.WHITE);
            if (isSelected()) g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(margin, margin, width - 1, height - 1, 7, 7);
        }
        // the number grows with the seat
        g.setColor(textColor);
        g.setFont(getFont().deriveFont(Font.BOLD, isSelected() ? 12.5f : 11f));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (getWidth() - metrics.stringWidth(text)) / 2, (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
        g.dispose();
    }
}
