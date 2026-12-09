package movies.ui.components;

import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;
import movies.entity.vo.SeatVO;

import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

/** One seat on the map. The color shows the seat type; W and C mark wheelchair and companion seats, × a taken seat. */
public class SeatButton extends JToggleButton {
    public static final Color SELECTED = new Color(21, 64, 116);
    public static final Color TAKEN = new Color(60, 63, 70);

    private final transient SeatVO seat;

    public SeatButton(SeatVO seat) {
        super(!seat.isFree() ? "×" : switch (seat.getAccessibilityType()) {
            case WHEELCHAIR -> "W";
            case COMPANION -> "C";
            case NONE -> Integer.toString(seat.getNumber());
        });
        this.seat = seat;
        setEnabled(seat.isFree());
        setForeground(Theme.TEXT);
        setFont(getFont().deriveFont(Font.BOLD, 11f));
        // Opaque, without the look and feel's own fill, so the seat shows exactly the color set in showState().
        // The order matters: setContentAreaFilled also sets opaque.
        setContentAreaFilled(false);
        setOpaque(true);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(seat.isFree() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        UiSupport.fixSize(this, 30, 28);
        String accessibility = seat.getAccessibilityType() == AccessibilityType.NONE ? "" : ", " + seat.getAccessibilityType().getDisplayName();
        String description = "Seat " + seat.getLabel() + ", " + seat.getCategory().getDisplayName() + ", " + UiSupport.money(seat.getPriceText()) + accessibility + (seat.isFree() ? ", available" : ", taken");
        setToolTipText(description);
        getAccessibleContext().setAccessibleName(description);
        addItemListener(e -> showState());
        showState();
    }

    public static Color categoryColor(SeatCategory category) {
        return switch (category) {
            case BASIC -> new Color(60, 141, 216);
            case ENHANCED -> new Color(43, 154, 148);
            case LUXURY -> new Color(157, 112, 195);
        };
    }

    public SeatVO getSeat() {
        return seat;
    }

    // A selected seat turns dark blue with a white ring.
    private void showState() {
        setBackground(!seat.isFree() ? TAKEN : isSelected() ? SELECTED : categoryColor(seat.getCategory()));
        setBorder(isSelected() ? BorderFactory.createLineBorder(Color.WHITE, 2) : BorderFactory.createEmptyBorder(2, 2, 2, 2));
    }
}
