package movies.ui;

import movies.entity.vo.BookingVO;
import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;

import java.time.LocalDate;

/**
 * How a panel asks the main window to switch screens. MainFrame implements it, so panels never
 * know about each other or about the CardLayout.
 */
public interface Navigator {

    // The logged-in customer's id, or null before login.
    String getCurrentCustomerId();

    void showBrowse();

    // A movie, the nights it plays, and the night to open on (null: its first night); lists every
    // cinema showing it in the city, or in every city when city is null.
    void showMovieDetails(MovieVO movie, String city, java.util.List<LocalDate> dates, LocalDate initialDate);

    void showLastMovieDetails();

    // Back to the movie's showtimes, refreshed, from a seat, parking or admission screen.
    void showLastShowtimes();

    // Seat, parking or admission screen, picked from the theater type.
    void showSelection(ShowtimeVO showtime);

    void showSelectionFromMovieDetails(ShowtimeVO showtime);

    // Opens checkout for a new RESERVED booking (CheckoutDialog).
    void showCheckout(BookingVO booking);

    // The signed-in customer's bookings and e-tickets (MyBookingsPanel).
    void showMyBookings();
}
