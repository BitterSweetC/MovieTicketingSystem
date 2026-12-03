package movies.entity.po.theater;

import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ScreeningArea;

// An open-air theater: general admission, always a double feature, food by delivery only.
public class OutdoorTheater extends Theater {

    public OutdoorTheater(String theaterId, String name, String city, String address) {
        super(theaterId, name, city, address);
    }

    @Override
    public boolean supportsArea(ScreeningArea area) {
        return area instanceof OutdoorScreeningArea;
    }

    @Override
    public int getShowsPerBooking() {
        return 2;
    }

    @Override
    public String getVenueType() {
        return OUTDOOR;
    }

    @Override
    public String getVenueLabel() {
        return "Outdoor";
    }
}
