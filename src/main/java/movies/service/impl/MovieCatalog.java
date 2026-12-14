package movies.service.impl;

import java.util.Collections;
import movies.dao.BookingDao;
import movies.dao.MovieDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.dto.MovieSearchDTO;
import movies.entity.enums.SortBy;
import movies.entity.po.Movie;
import movies.entity.po.Show;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.area.Seat;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.po.theater.Theater;
import movies.entity.vo.MovieVO;
import movies.entity.vo.CinemaProgram;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.SeatMapVO;
import movies.entity.vo.SeatVO;
import movies.entity.vo.ShowtimeVO;
import movies.entity.vo.TheaterShowtimesVO;
import movies.entity.vo.TheaterMoviesVO;
import movies.exception.BookingException;
import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public class MovieCatalog {

    // members may book an early-booking show this long before everyone else
    static final int EARLY_BOOKING_HOURS = 24;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a", Locale.ENGLISH);

    private final MovieDao movieDao;
    private final TheaterDao theaterDao;
    private final ShowDao showDao;
    private final BookingDao bookingDao;
    private final ConnectionFactory connections;
    private final Clock clock;

    public MovieCatalog(MovieDao movieDao, TheaterDao theaterDao, ShowDao showDao, BookingDao bookingDao, ConnectionFactory connections, Clock clock) {
        this.movieDao = movieDao;
        this.theaterDao = theaterDao;
        this.showDao = showDao;
        this.bookingDao = bookingDao;
        this.connections = connections;
        this.clock = clock;
    }

    // browse and search

    public List<String> getCities() {
        return theaterDao.findCities();
    }

    public List<TheaterMoviesVO> getTheatersWithMovies(String city, LocalDate date) {
        if (date == null) {
            throw new BookingException("Please choose a date.");
        }
        List<Theater> theaters = theaterDao.findByCity(city);
        List<Show> shows = showDao.findByCityDate(city, date);
        Map<String, Map<String, MovieVO>> moviesByTheater = new LinkedHashMap<>();
        Lookup lookup = new Lookup(theaters, shows);
        for (Show show : shows) {
            Movie movie = show.getMovie();
            if (!movie.isAvailableOnDate(date)) {
                continue;
            }
            Offer offer = offerFor(show, lookup);
            if (isSellable(offer)) {
                String theaterId = offer.theater.getTheaterId();
                if (!moviesByTheater.containsKey(theaterId)) {
                    moviesByTheater.put(theaterId, new LinkedHashMap<>());
                }
                moviesByTheater.get(theaterId).put(movie.getMovieId(), MovieVO.from(movie));
            }
        }
        List<TheaterMoviesVO> result = new ArrayList<>();
        for (Theater theater : theaters) {
            Map<String, MovieVO> movies = moviesByTheater.getOrDefault(theater.getTheaterId(), Collections.emptyMap());
            result.add(new TheaterMoviesVO(theater.getTheaterId(), theater.getName(), theater.getAddress(),
                    theater.getVenueLabel(), Collections.unmodifiableList(new ArrayList<>(movies.values()))));
        }
        return result;
    }

    public CinemaProgram getCinemaProgram(String city) {
        LocalDate today = LocalDate.now(clock);
        List<Theater> theaters = theaterDao.findByCity(city);
        List<Show> shows = showDao.findFromDate(city, today);
        Lookup lookup = new Lookup(theaters, shows);
        Map<String, Map<String, MovieVO>> titles = new HashMap<>();
        Map<String, Map<String, List<LocalDate>>> dates = new HashMap<>();
        for (Show show : shows) {
            Movie movie = show.getMovie();
            LocalDate day = show.getStartTime().toLocalDate();
            Offer offer = offerFor(show, lookup);
            if (!movie.isAvailableOnDate(day) || !isSellable(offer)) continue;
            String id = offer.theater.getTheaterId();
            if (!titles.containsKey(id)) {
                titles.put(id, new LinkedHashMap<>());
                dates.put(id, new HashMap<>());
            }
            String movieId = movie.getMovieId();
            Map<String, MovieVO> movies = titles.get(id);
            Map<String, List<LocalDate>> movieDates = dates.get(id);
            if (!movies.containsKey(movieId)) {
                movies.put(movieId, MovieVO.from(movie));
                movieDates.put(movieId, new ArrayList<>());
            }
            List<LocalDate> days = movieDates.get(movieId);
            if (!days.contains(day)) {
                days.add(day);
            }
        }
        List<CinemaProgram.Venue> venues = new ArrayList<>();
        for (Theater theater : theaters) {
            String id = theater.getTheaterId();
            Map<String, MovieVO> movies = titles.getOrDefault(id, Collections.emptyMap());
            Map<String, List<LocalDate>> movieDates = dates.getOrDefault(id, Collections.emptyMap());
            venues.add(new CinemaProgram.Venue(id, theater.getName(),
                    Collections.unmodifiableList(new ArrayList<>(movies.values())), movieDates));
        }
        List<MovieVO> upcoming = new ArrayList<>();
        for (Movie movie : movieDao.findAll()) {
            if (movie.getReleaseDate().isAfter(today)) {
                upcoming.add(MovieVO.from(movie));
            }
        }
        return new CinemaProgram(venues, upcoming, today);
    }

    public List<String> getGenres() {
        return movieDao.findAllGenres();
    }

    // movies with at least one sellable show in that city on that date
    public List<MovieVO> browseCurrentlyPlaying(String city, LocalDate viewingDate, SortBy sortBy) {
        MovieSearchDTO search = new MovieSearchDTO();
        search.setCity(city);
        search.setViewingDate(viewingDate);
        search.setSortBy(sortBy);
        return searchMovies(search);
    }

    /**
     * same as browse, plus the title, genre and release date filters. A blank city searches every
     * city; a null viewing date searches every night from today on.
     */
    public List<MovieVO> searchMovies(MovieSearchDTO search) {
        if (search == null) {
            throw new BookingException("Please enter what to search for.");
        }
        LocalDate date = search.getViewingDate();
        List<Show> shows = date == null ? showDao.findFromDate(search.getCity(), LocalDate.now(clock)) : showDao.findByCityDate(search.getCity(), date);
        Lookup lookup = new Lookup(theaterDao.findByCity(search.getCity()), shows);
        Map<String, Movie> found = new LinkedHashMap<>();
        for (Show show : shows) {
            Movie movie = show.getMovie();
            if (found.containsKey(movie.getMovieId()) || !movie.isAvailableOnDate(show.getStartTime().toLocalDate()) || !movie.matches(search.getTitle(), search.getGenre(), search.getReleaseDate())) {
                continue;
            }
            if (isSellable(offerFor(show, lookup))) {
                found.put(movie.getMovieId(), movie);
            }
        }
        List<Movie> sorted = new ArrayList<>(found.values());
        sorted.sort(MovieSortStrategy.forSortBy(search.getSortBy()));
        List<MovieVO> result = new ArrayList<>();
        for (Movie movie : sorted) {
            result.add(MovieVO.from(movie));
        }
        return result;
    }

    // open the details of a movie and add 1 to its view count
    public MovieVO viewMovieDetails(String movieId) {
        if (!movieDao.incrementViewCount(movieId)) {
            throw new BookingException("Movie not found.");
        }
        Movie movie = movieDao.findById(movieId).orElseThrow(() -> new BookingException("Movie not found."));
        return MovieVO.from(movie);
    }

    // showtimes

    /**
     * the theaters showing that movie in the city on that date, with their showtimes, sorted by
     * city and then by name; a blank city means every city.
     * A double feature is listed once with both movies, whichever movie it was found from.
     * Shows that have already started are left out.
     */
    public List<TheaterShowtimesVO> findShows(String movieId, String city, LocalDate date) {
        if (date == null) {
            throw new BookingException("Please choose a date.");
        }
        movieDao.findById(movieId).orElseThrow(() -> new BookingException("Movie not found."));
        LocalDateTime now = now();
        Lookup lookup = new Lookup();
        Map<Theater, List<ShowtimeVO>> byTheater = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (Show show : showDao.findByMovieCityDate(movieId, city, date)) {
            Offer offer = offerFor(show, lookup);
            if (!now.isBefore(offer.first().getStartTime()) || !seen.add(offer.first().getShowId())) {
                continue;
            }
            if (!byTheater.containsKey(offer.theater)) {
                byTheater.put(offer.theater, new ArrayList<>());
            }
            byTheater.get(offer.theater).add(toShowtimeVO(offer, now));
        }
        List<Theater> theaters = new ArrayList<>(byTheater.keySet());
        theaters.sort(Comparator.comparing(Theater::getCity, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Theater::getName, String.CASE_INSENSITIVE_ORDER));

        List<TheaterShowtimesVO> result = new ArrayList<>();
        for (Theater theater : theaters) {
            List<ShowtimeVO> times = byTheater.get(theater);
            times.sort(Comparator.comparing(ShowtimeVO::getStartTime));
            result.add(TheaterShowtimesVO.from(theater, times));
        }
        return result;
    }

    // one show (or the pair it belongs to), for the header of the selection screens
    public ShowtimeVO getShowtime(String showId) {
        Show show = findShow(showId);
        return toShowtimeVO(offerFor(show, new Lookup()), now());
    }

    // availability

    // the auditorium layout with each seat's category, facilities, price and status
    public SeatMapVO getSeatMap(String showId) {
        Show show = findShow(showId);
        Theater theater = new Lookup().theater(show.getScreeningArea());
        if (!(show.getScreeningArea() instanceof IndoorAuditorium) || !(theater instanceof IndoorTheater)) {
            throw new BookingException("This show has no seat map: it is not in an indoor auditorium.");
        }
        IndoorAuditorium room = (IndoorAuditorium) show.getScreeningArea();
        IndoorTheater indoor = (IndoorTheater) theater;
        Set<String> taken = withConnection(c -> bookingDao.findTakenSeatIds(c, show.getShowId()));
        List<SeatVO> seats = new ArrayList<>();
        int free = 0;
        for (Seat seat : room.getSeats()) {
            boolean isTaken = taken.contains(seat.getSeatId());
            if (!isTaken) {
                free++;
            }
            seats.add(SeatVO.from(seat, indoor.getSeatPrice(show, seat), isTaken));
        }
        SeatMapVO map = new SeatMapVO();
        map.setShowId(show.getShowId());
        map.setMovieTitle(show.getMovie().getTitle());
        map.setTheaterName(theater.getName());
        map.setAreaName(room.getName());
        map.setFormatLabel(room.getFormat().getDisplayName());
        map.setStartTime(show.getStartTime());
        map.setEndTime(show.getEndTime());
        map.setRows(Collections.unmodifiableList(new ArrayList<>(room.getRows().keySet())));
        map.setMaxSeatNumber(room.getMaxSeatNumber());
        map.setSeats(seats);
        map.setFreeSeats(free);
        return map;
    }

    // parking spaces of a drive-in double feature: a space is free only if it is free in both shows
    public List<ParkingSpaceVO> getParkingMap(String showId) {
        Show show = findShow(showId);
        if (!(show.getScreeningArea() instanceof DriveInScreeningArea)) {
            throw new BookingException("This show has no parking spaces: it is not at a drive-in.");
        }
        DriveInScreeningArea lot = (DriveInScreeningArea) show.getScreeningArea();
        Offer offer = requireValid(offerFor(show, new Lookup()));
        Set<String> taken = withConnection(c -> {
            Set<String> ids = new HashSet<>();
            for (Show s : offer.shows) {
                ids.addAll(bookingDao.findTakenSpaceIds(c, s.getShowId()));
            }
            return ids;
        });
        Money price = offer.first().getBasePrice();
        List<ParkingSpaceVO> spaces = new ArrayList<>();
        for (ParkingSpace space : lot.getParkingSpaces()) {
            spaces.add(ParkingSpaceVO.from(space, price, taken.contains(space.getSpaceId())));
        }
        return spaces;
    }

    // admissions left for an outdoor double feature: the smaller of the two shows' remaining capacity
    public int getRemainingCapacity(String showId) {
        Show show = findShow(showId);
        if (!(show.getScreeningArea() instanceof OutdoorScreeningArea)) {
            throw new BookingException("This show has no general admission: it is not at an outdoor theater.");
        }
        OutdoorScreeningArea area = (OutdoorScreeningArea) show.getScreeningArea();
        Offer offer = requireValid(offerFor(show, new Lookup()));
        return withConnection(c -> {
            int remaining = area.getAdmissionCapacity();
            for (Show s : offer.shows) {
                remaining = Math.min(remaining, area.getAdmissionCapacity() - bookingDao.countAdmissions(c, s.getShowId()));
            }
            return Math.max(0, remaining);
        });
    }

    // helpers

    // what one booking of a show covers: the show itself, or its double-feature pair
    private static final class Offer {
        private final Theater theater;
        private final List<Show> shows;
        private final boolean valid;

        private Offer(Theater theater, List<Show> shows, boolean valid) {
            this.theater = theater;
            this.shows = shows;
            this.valid = valid;
        }

        Show first() {
            return shows.get(0);
        }
    }

    // cache theaters by area id for the length of one call
    private final class Lookup {
        private final Map<String, Theater> theaters = new HashMap<>();
        private final Map<String, List<Show>> pairs = new HashMap<>();

        private Lookup() {
        }

        private Lookup(List<Theater> theaters, List<Show> shows) {
            for (Theater theater : theaters) {
                for (ScreeningArea area : theater.getScreeningAreas()) {
                    this.theaters.put(area.getAreaId(), theater);
                }
            }
            for (Show show : shows) {
                if (show.isDoubleFeature()) {
                    String pairId = show.getPairId();
                    if (!pairs.containsKey(pairId)) {
                        pairs.put(pairId, new ArrayList<>());
                    }
                    pairs.get(pairId).add(show);
                }
            }
        }

        Theater theater(ScreeningArea area) {
            String id = area.getAreaId();
            if (!theaters.containsKey(id)) {
                Theater theater = theaterDao.findByAreaId(id)
                        .orElseThrow(() -> new DataAccessException("No theater owns area " + id));
                theaters.put(id, theater);
            }
            return theaters.get(id);
        }

        List<Show> pair(String pairId) {
            return pairs.containsKey(pairId) ? pairs.get(pairId) : showDao.findPair(pairId);
        }
    }

    private Offer offerFor(Show show, Lookup lookup) {
        Theater theater = lookup.theater(show.getScreeningArea());
        if (theater.getShowsPerBooking() == 1) {
            return new Offer(theater, Collections.singletonList(show), !show.isDoubleFeature());
        }
        if (!show.isDoubleFeature()) {
            return new Offer(theater, Collections.singletonList(show), false);
        }
        List<Show> pair = lookup.pair(show.getPairId());
        boolean valid = pair.size() == 2 && pair.get(0).isValidPartner(pair.get(1)) && pair.contains(show);
        return valid ? new Offer(theater, pair, true) : new Offer(theater, Collections.singletonList(show), false);
    }

    // sellable = a valid show or pair whose first show has not started (sales cutoff)
    private boolean isSellable(Offer offer) {
        return offer.valid && now().isBefore(offer.first().getStartTime());
    }

    private Offer requireValid(Offer offer) {
        if (!offer.valid) {
            throw new BookingException("The schedule of this double feature is incomplete, so it cannot be sold.");
        }
        return offer;
    }

    private ShowtimeVO toShowtimeVO(Offer offer, LocalDateTime now) {
        Show first = offer.first();
        Show second = offer.shows.size() > 1 ? offer.shows.get(1) : null;
        ScreeningArea area = first.getScreeningArea();
        String format = area instanceof IndoorAuditorium ? ((IndoorAuditorium) area).getFormat().getDisplayName() : "";
        ShowtimeVO vo = new ShowtimeVO();
        vo.setShowId(first.getShowId());
        vo.setVenueType(offer.theater.getVenueType());
        vo.setTheaterName(offer.theater.getName());
        vo.setAreaName(area.getName());
        vo.setFormatLabel(format);
        vo.setMovieTitle(first.getMovie().getTitle());
        vo.setPosterFile(first.getMovie().getPosterFile());
        vo.setStartTime(first.getStartTime());
        vo.setEndTime(first.getEndTime());
        if (second != null) {
            vo.setSecondShowId(second.getShowId());
            vo.setSecondMovieTitle(second.getMovie().getTitle());
            vo.setSecondPosterFile(second.getMovie().getPosterFile());
            vo.setSecondStartTime(second.getStartTime());
            vo.setSecondEndTime(second.getEndTime());
        }
        vo.setPriceText(first.getBasePrice().toString());
        vo.setSellable(offer.valid && now.isBefore(first.getStartTime()));
        vo.setNote(note(offer, now));
        return vo;
    }

    private String note(Offer offer, LocalDateTime now) {
        Show first = offer.first();
        if (!offer.valid) {
            return "Schedule incomplete: this double feature cannot be sold.";
        }
        if (!now.isBefore(first.getStartTime())) {
            return "Sales closed: the show has started.";
        }
        LocalDateTime membersFrom = first.getSalesOpenAt();
        if (membersFrom != null) {
            LocalDateTime everyoneFrom = membersFrom.plusHours(EARLY_BOOKING_HOURS);
            if (now.isBefore(everyoneFrom)) {
                return "Early booking: members from " + WHEN.format(membersFrom) + ", everyone from " + WHEN.format(everyoneFrom) + ".";
            }
        }
        return "";
    }

    private Show findShow(String showId) {
        return showDao.findById(showId).orElseThrow(() -> new BookingException("Show not found."));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private <T> T withConnection(Function<Connection, T> work) {
        try (Connection c = connections.getConnection()) {
            return work.apply(c);
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        }
    }
}
