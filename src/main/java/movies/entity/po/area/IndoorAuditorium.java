package movies.entity.po.area;

import movies.entity.enums.ScreenFormat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// An indoor room with its own seat layout and screen format.
public class IndoorAuditorium extends ScreeningArea {

    private static final Comparator<Seat> BY_POSITION =
            Comparator.comparing((Seat s) -> s.getRow().length())
                    .thenComparing(Seat::getRow)
                    .thenComparingInt(Seat::getNumber);

    private final List<Seat> seats = new ArrayList<>();
    private final ScreenFormat format;

    public IndoorAuditorium(String areaId, String name, ScreenFormat format) {
        super(areaId, name);
        this.format = format == null ? ScreenFormat.REGULAR : format;
    }

    // Adds a seat; refuses a second seat at the same row and number, or a repeated seatId.
    public void addSeat(Seat seat) {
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

    // All seats, front row first, then by number.
    public List<Seat> getSeats() {
        return List.copyOf(seats);
    }

    public Optional<Seat> findSeat(String seatId) {
        return seats.stream().filter(s -> s.getSeatId().equals(seatId)).findFirst();
    }

    // The seats grouped by row, in screen order (front row first). Rows may have different lengths.
    public Map<String, List<Seat>> getRows() {
        Map<String, List<Seat>> rows = new LinkedHashMap<>();
        for (Seat s : seats) {
            rows.computeIfAbsent(s.getRow(), r -> new ArrayList<>()).add(s);
        }
        return rows;
    }

    // The highest seat number in any row: the width of the seat grid.
    public int getMaxSeatNumber() {
        return seats.stream().mapToInt(Seat::getNumber).max().orElse(0);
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
