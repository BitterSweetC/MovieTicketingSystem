package movies.entity.po.area;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// a drive-in lot that sells parking spaces instead of seats
public class DriveInScreeningArea extends ScreeningArea {

    private final List<ParkingSpace> parkingSpaces = new ArrayList<>();

    public DriveInScreeningArea(String areaId, String name) {
        super(areaId, name);
    }

    public void addParkingSpace(ParkingSpace space) {
        Objects.requireNonNull(space, "space");
        for (ParkingSpace p : parkingSpaces) {
            if (p.getSpaceId().equals(space.getSpaceId()) || p.getLabel().equals(space.getLabel())) {
                throw new IllegalArgumentException("Parking space " + space.getLabel() + " already exists");
            }
        }
        parkingSpaces.add(space);
        parkingSpaces.sort(Comparator.comparing(ParkingSpace::getLabel));
    }

    public List<ParkingSpace> getParkingSpaces() {
        return Collections.unmodifiableList(new ArrayList<>(parkingSpaces));
    }

    public Optional<ParkingSpace> findParkingSpace(String spaceId) {
        for (ParkingSpace space : parkingSpaces) {
            if (space.getSpaceId().equals(spaceId)) {
                return Optional.of(space);
            }
        }
        return Optional.empty();
    }

    @Override
    public int getCapacity() {
        return parkingSpaces.size();
    }

    @Override
    public String getDetails() {
        return getName() + " · drive-in · " + parkingSpaces.size() + " parking spaces";
    }
}
