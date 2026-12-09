package movies.service.impl;

import movies.entity.vo.FoodOrderHistoryVO;
import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.dto.FoodOrderDTO;
import movies.entity.dto.MovieSearchDTO;
import movies.entity.dto.ParkingReservationDTO;
import movies.entity.dto.PaymentDTO;
import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.BookingStatus;
import movies.entity.enums.SortBy;
import movies.entity.vo.BookingVO;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.CustomerVO;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;
import movies.entity.vo.MovieVO;
import movies.entity.vo.CinemaProgram;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.SeatMapVO;
import movies.entity.vo.ServiceVO;
import movies.entity.vo.ShowtimeVO;
import movies.entity.vo.TheaterShowtimesVO;
import movies.entity.vo.TheaterMoviesVO;
import movies.entity.vo.TicketVO;
import movies.service.BookingSystem;
import movies.service.FoodService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Facade: forwards each call to the class of its feature owner (MovieCatalog, BookingManager,
 * MemberServices, FoodService), so the three of us never edit the same service class.
 */
public class BookingSystemImpl implements BookingSystem {

    private final MovieCatalog movieCatalog;
    private final BookingManager bookingManager;
    private final MemberServices memberServices;
    private final FoodService foodService;

    public BookingSystemImpl(MovieCatalog movieCatalog, BookingManager bookingManager, MemberServices memberServices, FoodService foodService) {
        this.movieCatalog = Objects.requireNonNull(movieCatalog, "movieCatalog");
        this.bookingManager = Objects.requireNonNull(bookingManager, "bookingManager");
        this.memberServices = Objects.requireNonNull(memberServices, "memberServices");
        this.foodService = Objects.requireNonNull(foodService, "foodService");
    }

    // Account

    @Override
    public CustomerVO getCustomer(String customerId) {
        return memberServices.getCustomer(customerId);
    }

    // Find a movie: MovieCatalog

    @Override
    public List<MovieVO> browseCurrentlyPlaying(String city, LocalDate viewingDate, SortBy sortBy) {
        return movieCatalog.browseCurrentlyPlaying(city, viewingDate, sortBy);
    }

    @Override
    public List<MovieVO> searchMovies(MovieSearchDTO search) {
        return movieCatalog.searchMovies(search);
    }

    @Override
    public MovieVO viewMovieDetails(String movieId) {
        return movieCatalog.viewMovieDetails(movieId);
    }

    @Override
    public List<TheaterShowtimesVO> findShows(String movieId, String city, LocalDate date) {
        return movieCatalog.findShows(movieId, city, date);
    }

    @Override
    public SeatMapVO getSeatMap(String showId) {
        return movieCatalog.getSeatMap(showId);
    }

    @Override
    public List<ParkingSpaceVO> getParkingMap(String showId) {
        return movieCatalog.getParkingMap(showId);
    }

    @Override
    public int getRemainingCapacity(String showId) {
        return movieCatalog.getRemainingCapacity(showId);
    }

    @Override
    public List<String> getCities() {
        return movieCatalog.getCities();
    }

    @Override
    public CinemaProgram getCinemaProgram(String city) { return movieCatalog.getCinemaProgram(city); }

    @Override
    public List<TheaterMoviesVO> getTheatersWithMovies(String city, LocalDate date) {
        return movieCatalog.getTheatersWithMovies(city, date);
    }

    @Override
    public List<String> getGenres() {
        return movieCatalog.getGenres();
    }

    @Override
    public ShowtimeVO getShowtime(String showId) {
        return movieCatalog.getShowtime(showId);
    }

    // Book and pay: BookingManager. Each reserve first asks MemberServices if this customer may book yet (B09).

    @Override
    public BookingVO reserveSeats(SeatReservationDTO request) {
        memberServices.requireBookingWindow(request.getCustomerId(), request.getShowId());
        return bookingManager.reserveSeats(request);
    }

    @Override
    public BookingVO reserveParkingSpaces(ParkingReservationDTO request) {
        memberServices.requireBookingWindow(request.getCustomerId(), request.getShowId());
        return bookingManager.reserveParkingSpaces(request);
    }

    @Override
    public BookingVO reserveAdmission(AdmissionReservationDTO request) {
        memberServices.requireBookingWindow(request.getCustomerId(), request.getShowId());
        return bookingManager.reserveAdmission(request);
    }

    @Override
    public List<TicketVO> checkout(PaymentDTO payment) {
        return bookingManager.checkout(payment);
    }

    @Override
    public BookingStatus cancelBooking(String customerId, String bookingId) {
        return bookingManager.cancelBooking(customerId, bookingId);
    }

    @Override
    public List<BookingVO> findBookingsByCustomerId(String customerId) {
        return bookingManager.findBookingsByCustomerId(customerId);
    }

    @Override
    public TicketVO getTicketDetails(String ticketId) {
        return bookingManager.getTicketDetails(ticketId);
    }

    // Account and extras: MemberServices

    @Override
    public CustomerVO purchaseUpgrade(String customerId, PaymentDTO payment) {
        return memberServices.purchaseUpgrade(customerId, payment);
    }

    @Override
    public List<BookingExtraVO> getConfirmedTickets(String customerId) {
        return memberServices.getConfirmedTickets(customerId);
    }

    @Override
    public BookingStatus cancelConfirmedBooking(String customerId, String bookingId) {
        return memberServices.cancelConfirmedBooking(customerId, bookingId);
    }

    @Override
    public List<ServiceVO> getAvailableServices(String customerId, String ticketId) {
        return memberServices.getAvailableServices(customerId, ticketId);
    }

    @Override
    public String requestService(String customerId, String serviceId, String ticketId) {
        return memberServices.requestService(customerId, serviceId, ticketId);
    }

    @Override
    public List<FoodProviderVO> getFoodProviders(String theaterId) {
        return foodService.getProviders(theaterId);
    }

    @Override
    public List<MenuItemVO> getFoodMenu(String theaterId, String providerId) {
        return foodService.getMenu(theaterId, providerId);
    }

    @Override
    public String orderFood(FoodOrderDTO order) {
        return foodService.order(order);
    }

    @Override
    public List<FoodOrderHistoryVO> findFoodOrders(String customerId, String bookingId) {
        return foodService.findFoodOrders(customerId, bookingId);
    }
}
