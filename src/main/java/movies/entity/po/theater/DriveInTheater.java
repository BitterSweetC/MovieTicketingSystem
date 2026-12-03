package movies.entity.po.theater;

import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.ScreeningArea;

// A drive-in: sells parking spaces, always a double feature, has a concession stand.
public class DriveInTheater extends Theater {

    public DriveInTheater(String theaterId, String name, String city, String address) {
        super(theaterId, name, city, address);
    }

    @Override
    public boolean supportsArea(ScreeningArea area) {
        return area instanceof DriveInScreeningArea;
    }

    @Override
    public int getShowsPerBooking() {
        return 2;
    }

    @Override
    public String getVenueType() {
        return DRIVE_IN;
    }

    @Override
    public String getVenueLabel() {
        return "Drive-in";
    }
}
