package movies.entity.po.area;

import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A seat in an indoor auditorium. It has no price and no booked flag: the price comes from the
 * theater and the show, and free or taken is worked out per show from active bookings.
 */
public class Seat {

    private final String seatId;
    private final String row;
    private final int number;
    private final SeatCategory category;
    private final AccessibilityType accessibilityType;

    public Seat(String seatId, String row, int number, SeatCategory category, AccessibilityType accessibilityType) {
        this.seatId = Objects.requireNonNull(seatId, "seatId");
        this.row = Objects.requireNonNull(row, "row");
        if (number <= 0) {
            throw new IllegalArgumentException("seat number must be positive");
        }
        this.number = number;
        this.category = Objects.requireNonNull(category, "category");
        this.accessibilityType = accessibilityType == null ? AccessibilityType.NONE : accessibilityType;
    }

    // The label printed on the seat, for example "A5".
    public String getLabel() {
        return row + number;
    }

    // What the seat offers: its category's facilities, plus wheelchair or companion use.
    public List<String> getFacilities() {
        List<String> facilities = new ArrayList<>(category.getFacilities());
        if (accessibilityType != AccessibilityType.NONE) {
            facilities.add(accessibilityType.getDisplayName());
        }
        return facilities;
    }

    public String getSeatId() { return seatId; }
    public String getRow() { return row; }
    public int getNumber() { return number; }
    public SeatCategory getCategory() { return category; }
    public AccessibilityType getAccessibilityType() { return accessibilityType; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Seat other && seatId.equals(other.seatId);
    }

    @Override
    public int hashCode() {
        return seatId.hashCode();
    }

    @Override
    public String toString() {
        return getLabel() + " " + category;
    }
}
