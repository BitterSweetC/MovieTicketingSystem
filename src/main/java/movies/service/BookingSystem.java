package movies.service;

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

import java.time.LocalDate;
import java.util.List;

/**
 * The one entry point the screens use. Every broken rule throws
 * movies.exception.BookingException with a message the GUI can show as it is.
 */
public interface BookingSystem {

    // Account

    CustomerVO getCustomer(String customerId);

    // Find a movie

    // Movies with at least one sellable show in that city that day, no duplicates.
    // A blank city means every city; a null date means any night from today on.
    List<MovieVO> browseCurrentlyPlaying(String city, LocalDate viewingDate, SortBy sortBy);

    // Same as browse, plus title, genre and release date (released on or after it) filters.
    List<MovieVO> searchMovies(MovieSearchDTO search);

    // Opens details and adds 1 to the movie's view count.
    MovieVO viewMovieDetails(String movieId);

    // Theaters, areas and showtimes of a movie on that date, sorted by city and theater name;
    // a blank city means every city. Double features as pairs.
    List<TheaterShowtimesVO> findShows(String movieId, String city, LocalDate date);

    // Auditorium layout with each seat's category, facilities, price and status.
    SeatMapVO getSeatMap(String showId);

    // Drive-in parking spaces, free only if free in both shows of the pair.
    List<ParkingSpaceVO> getParkingMap(String showId);

    // Outdoor admissions left across both shows of the pair.
    int getRemainingCapacity(String showId);

    // Book and pay

    BookingVO reserveSeats(SeatReservationDTO request);

    BookingVO reserveParkingSpaces(ParkingReservationDTO request);

    BookingVO reserveAdmission(AdmissionReservationDTO request);

    // Pays, confirms and issues tickets; repeat calls return the same tickets.
    List<TicketVO> checkout(PaymentDTO payment);

    BookingStatus cancelBooking(String customerId, String bookingId);

    List<BookingVO> findBookingsByCustomerId(String customerId);

    TicketVO getTicketDetails(String ticketId);

    // Account and extras

    CustomerVO purchaseUpgrade(String customerId, PaymentDTO payment);

    List<BookingExtraVO> getConfirmedTickets(String customerId);

    BookingStatus cancelConfirmedBooking(String customerId, String bookingId);

    // ticketId may be null for membership services.
    List<ServiceVO> getAvailableServices(String customerId, String ticketId);

    String requestService(String customerId, String serviceId, String ticketId);

    List<FoodProviderVO> getFoodProviders(String theaterId);

    List<MenuItemVO> getFoodMenu(String theaterId, String providerId);

    String orderFood(FoodOrderDTO order);

    // Added for the browse and selection screens

    // Every city with a theater, for the browse screen.
    List<String> getCities();

    // Every theater's movies and nights from today, and the coming-soon list; a blank city means every city.
    CinemaProgram getCinemaProgram(String city);

    List<TheaterMoviesVO> getTheatersWithMovies(String city, LocalDate date);

    // Every genre, for the search filter.
    List<String> getGenres();

    // One show (or its pair) for the header of the seat, parking and admission screens.
    ShowtimeVO getShowtime(String showId);

    List<FoodOrderHistoryVO> findFoodOrders(String customerId, String bookingId);
}
