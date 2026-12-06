package movies.ui.components;

import movies.entity.enums.BookingStatus;
import movies.entity.enums.VenueType;
import movies.entity.vo.TicketVO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * One e-ticket drawn as a card (B07): the movie (or both movies of a double feature), the theater,
 * area and time, the seat, parking space or general admission, and the confirmation code.
 * Used by the checkout dialog after paying and by My Bookings.
 */
public final class TicketCard extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color EDGE = new Color(70, 75, 85);
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(171, 176, 186);
    private static final Color BLUE = new Color(58, 139, 216);
    private static final Color RED = new Color(239, 143, 134);

    public TicketCard(TicketVO ticket) {
        super(new BorderLayout(18, 0));
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EDGE, 1, true), new EmptyBorder(14, 18, 14, 18)));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(label(heading(ticket), 11, BLUE, Font.BOLD));
        left.add(Box.createVerticalStrut(6));
        left.add(label(ticket.getMovieTitle(), 17, WHITE, Font.BOLD));
        if (ticket.isDoubleFeature()) {
            left.add(label("+ " + ticket.getSecondMovieTitle(), 15, WHITE, Font.BOLD));
        }
        left.add(Box.createVerticalStrut(6));
        left.add(label(ticket.getTheaterName() + "  ·  " + ticket.getAreaName(), 13, MUTED, Font.PLAIN));
        left.add(label(when(ticket), 13, MUTED, Font.PLAIN));
        if (ticket.getBookingStatus() == BookingStatus.CANCELLED) {
            left.add(Box.createVerticalStrut(6));
            left.add(label("CANCELLED · not valid", 12, RED, Font.BOLD));
        }
        add(left, BorderLayout.CENTER);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(label(place(ticket), 11, MUTED, Font.BOLD));
        right.add(label(ticket.getLocationLabel(), 24, WHITE, Font.BOLD));
        right.add(Box.createVerticalStrut(8));
        right.add(label("CODE", 11, MUTED, Font.BOLD));
        right.add(label(ticket.getConfirmationCode(), 16, BLUE, Font.BOLD));
        add(right, BorderLayout.EAST);

        JLabel id = label("Ticket " + ticket.getTicketId(), 10, MUTED, Font.PLAIN);
        id.setBorder(new EmptyBorder(8, 0, 0, 0));
        add(id, BorderLayout.SOUTH);
    }

    // As wide as there is room for, but only as tall as its content, so a list of cards doesn't stretch.
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    // "E-TICKET · INDOOR" and so on.
    private static String heading(TicketVO ticket) {
        String kind = "INDOOR";
        if (ticket.getVenueType() == VenueType.DRIVE_IN) {
            kind = "DRIVE-IN · ONE CAR";
        } else if (ticket.getVenueType() == VenueType.OUTDOOR) {
            kind = "OPEN AIR · ADMIT ONE";
        }
        if (ticket.isDoubleFeature()) {
            kind = kind + " · DOUBLE FEATURE";
        }
        return "E-TICKET · " + kind;
    }

    // What the big label on the right is.
    private static String place(TicketVO ticket) {
        if (ticket.getSeatCategory() != null) {
            return "SEAT · " + ticket.getSeatCategory().getDisplayName().toUpperCase();
        }
        if (ticket.getVenueType() == VenueType.DRIVE_IN) {
            return "PARKING SPACE";
        }
        return "ENTRY";
    }

    // The day and the time(s) of the show or both shows.
    private static String when(TicketVO ticket) {
        String text = UiSupport.day(ticket.getStartTime().toLocalDate()) + "  ·  "
                + UiSupport.time(ticket.getStartTime()) + "-" + UiSupport.time(ticket.getEndTime());
        if (ticket.isDoubleFeature()) {
            text = text + ", then " + UiSupport.time(ticket.getSecondStartTime())
                    + "-" + UiSupport.time(ticket.getSecondEndTime());
        }
        return text;
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
