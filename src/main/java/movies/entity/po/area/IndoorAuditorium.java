package movies.entity.po.area;

import movies.entity.enums.ScreenFormat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// an indoor room with its own seat layout and screen format
public class IndoorAuditorium extends ScreeningArea {

    private static final Comparator<Seat> BY_POSITION = Comparator.comparing((Seat s) -> s.getRow().length()).thenComparing(Seat::getRow).thenComparingInt(Seat::getNumber);

    private final List<Seat> seats = new ArrayList<>();
    private final ScreenFormat format;

    public IndoorAuditorium(String areaId, String name, ScreenFormat format) {
        super(areaId, name);
        this.format = format == null ? ScreenFormat.REGULAR : format;
    }

    // add a seat; refuse a second seat at the same row and number, or a repeated seatId
    public void addSeat(Seat seat) {
        Objects.requireNonNull(seat, "seat");
        for (Seat s : seats) {
            if (s.getSeatId().equals(seat.getSeatId())) {
                throw new IllegalArgumentException("Seat " + seat.getSeatId() + " already exists");
            }
            if (s.getRow().equals(seat.getRow()) && s.getNumber() == seat.getNumber()) {
                throw new IllegalArgumentException("Seat " + seat.getLabel() + " already exists in " + getName());
            }
        }
        seats.add(seat);
        seats.sort(BY_POSITION);
    }

    // all seats, front row first, then by number
    public List<Seat> getSeats() {
        return Collections.unmodifiableList(new ArrayList<>(seats));
    }

    public Optional<Seat> findSeat(String seatId) {
        for (Seat seat : seats) {
            if (seat.getSeatId().equals(seatId)) {
                return Optional.of(seat);
            }
        }
        return Optional.empty();
    }

    // the seats grouped by row, in screen order (front row first). Rows may have different lengths
    public Map<String, List<Seat>> getRows() {
        Map<String, List<Seat>> rows = new LinkedHashMap<>();
        for (Seat s : seats) {
            String row = s.getRow();
            if (!rows.containsKey(row)) {
                rows.put(row, new ArrayList<>());
            }
            rows.get(row).add(s);
        }
        return rows;
    }

    // the highest seat number in any row: the width of the seat grid
    public int getMaxSeatNumber() {
        int max = 0;
        for (Seat seat : seats) {
            max = Math.max(max, seat.getNumber());
        }
        return max;
    }

    public ScreenFormat getFormat() {
        return format;
    }

    @Override
    public int getCapacity() {
        return seats.size();
    }

    @Override
    public String getDetails() {
        return getName() + " · " + format.getDisplayName() + " · " + seats.size() + " seats";
    }
}
