package movies.entity.po.theater;

import movies.entity.Money;
import movies.entity.enums.SeatCategory;
import movies.entity.enums.VenueType;
import movies.entity.po.Show;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.area.Seat;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * an indoor theater with seated auditoriums. Each indoor theater sets its own extra price per
 * seat category, so the same seat type can cost more here than in another theater.
 */
public class IndoorTheater extends Theater {

    private final Map<SeatCategory, Money> seatSurcharges = new EnumMap<>(SeatCategory.class);

    public IndoorTheater(String theaterId, String name, String city, String address) {
        super(theaterId, name, city, address);
    }

    @Override
    public boolean supportsArea(ScreeningArea area) {
        return area instanceof IndoorAuditorium;
    }

    @Override
    public int getShowsPerBooking() {
        return 1;
    }

    @Override
    public VenueType getVenueType() {
        return VenueType.INDOOR;
    }

    public void setSeatSurcharge(SeatCategory category, Money surcharge) {
        if (surcharge.isNegative()) {
            throw new IllegalArgumentException("surcharge must not be negative");
        }
        seatSurcharges.put(category, surcharge);
    }

    // the extra price for that category; zero if the theater has not set one
    public Money getSeatSurcharge(SeatCategory category) {
        return seatSurcharges.getOrDefault(category, Money.ZERO);
    }

    public Map<SeatCategory, Money> getSeatSurcharges() {
        return Collections.unmodifiableMap(new EnumMap<>(seatSurcharges));
    }

    // show.basePrice + this theater's surcharge for the seat's category
    public Money getSeatPrice(Show show, Seat seat) {
        return show.getBasePrice().plus(getSeatSurcharge(seat.getCategory()));
    }
}
