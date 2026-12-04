package movies.ui;

import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.vo.BookingVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.ShowHeader;
import movies.ui.components.UiSupport;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;

/**
 * General admission for an outdoor double feature: no seats, the customer says how many
 * people are coming. Admissions left is the smaller of the two shows' remaining capacity.
 */
public class AdmissionPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_PER_BOOKING = 10;

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JPanel header = new JPanel(new BorderLayout());
    private final JPanel body = new JPanel();
    private final JSpinner count = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
    private final JLabel total = new JLabel(" ");
    private final JButton reserve = new JButton("Reserve tickets");

    private transient ShowtimeVO showtime;
    private int capacityRequest;

    public AdmissionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;

        JPanel top = new JPanel(new BorderLayout());
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton back = new JButton("Back to showtimes");
        back.addActionListener(e -> navigator.showLastShowtimes());
        nav.add(back);
        top.add(nav, BorderLayout.NORTH);
        top.add(header, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        body.setLayout(new GridLayout(0, 1));
        JPanel holder = new JPanel(new BorderLayout());
        holder.add(body, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);

        count.addChangeListener(e -> updateTotal());
        reserve.addActionListener(e -> reserve());
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        refresh();
    }

    public void refresh() {
        if (showtime == null) {
            return;
        }
        header.removeAll();
        header.add(ShowHeader.of(showtime), BorderLayout.CENTER);
        body.removeAll();
        reserve.setEnabled(false);
        String showId = showtime.getShowId();
        int request = ++capacityRequest;
        body.add(new JLabel("Loading availability..."));
        revalidate();
        repaint();
        MovieUiWork.run(this, () -> bookingSystem.getRemainingCapacity(showId), remaining -> {
            if (request != capacityRequest) {
                return;
            }
            showCapacity(remaining);
        });
    }

    private void showCapacity(Integer remaining) {
        body.removeAll();
        if (remaining == null) {
            body.add(new JLabel("Could not load the remaining admissions."));
        } else if (remaining == 0) {
            body.add(new JLabel("Sold out: no admissions left for this double feature."));
        } else {
            body.add(new JLabel(remaining + " admission(s) left for both movies."));
            body.add(new JLabel("General admission, no reserved seats. "
                    + UiSupport.money(showtime.getPriceText()) + " per person covers both movies."));
            count.setModel(new SpinnerNumberModel(1, 1, Math.min(remaining, MAX_PER_BOOKING), 1));
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
            row.add(new JLabel("Number of people:"));
            row.add(count);
            row.add(total);
            row.add(reserve);
            body.add(row);
            updateTotal();
        }
        revalidate();
        repaint();
    }

    private void updateTotal() {
        if (showtime == null) {
            return;
        }
        int n = (Integer) count.getValue();
        total.setText("Total: " + UiSupport.money(new BigDecimal(showtime.getPriceText()).multiply(BigDecimal.valueOf(n))));
        reserve.setEnabled(showtime.isSellable());
    }

    private void reserve() {
        if (!reserve.isEnabled()) {
            return;
        }
        AdmissionReservationDTO dto = new AdmissionReservationDTO();
        dto.setCustomerId(navigator.getCurrentCustomerId());
        dto.setShowId(showtime.getShowId());
        dto.setAdmissionCount((Integer) count.getValue());
        reserve.setEnabled(false);
        MovieUiWork.run(this, () -> bookingSystem.reserveAdmission(dto), booking -> {
            if (booking != null) {
                navigator.showCheckout(booking);
            }
            refresh();
        });
    }
}
