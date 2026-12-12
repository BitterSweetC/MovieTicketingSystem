package movies.dao;

import movies.entity.po.theater.Theater;

import java.util.List;
import java.util.Optional;

// read theaters with their areas, seats, parking spaces and seat surcharges
public interface TheaterDao {

    Optional<Theater> findById(String theaterId);

    // the theater that owns that screening area
    Optional<Theater> findByAreaId(String areaId);

    // theaters in a city, A to Z; a blank city means every city
    List<Theater> findByCity(String city);

    // every city that has a theater, A to Z, for the browse screen
    List<String> findCities();
}
