package movies.ui;

import movies.entity.dto.ParkingReservationDTO;
import movies.entity.vo.BookingVO;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.ShowHeader;
import movies.ui.components.UiSupport;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parking spaces of a drive-in double feature. A space is free only if it is free for both
 * movies. One ticket per space covers both movies, priced at the first show's base price.
 */
public class ParkingSelectionPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JPanel header = new JPanel(new BorderLayout());
    private final JPanel spacesHolder = new JPanel(new BorderLayout());
    private final JLabel selection = new JLabel(" ");
    private final JButton reserve = new JButton("Reserve parking");
    private final Map<JCheckBox, ParkingSpaceVO> boxes = new LinkedHashMap<>();

    private transient ShowtimeVO showtime;
    private int mapRequest;

    public ParkingSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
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

        add(new JScrollPane(spacesHolder), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(selection, BorderLayout.CENTER);
        reserve.addActionListener(e -> reserve());
        bottom.add(reserve, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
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
        spacesHolder.removeAll();
        boxes.clear();
        reserve.setEnabled(false);
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        spacesHolder.add(new JLabel("Loading parking spaces..."), BorderLayout.NORTH);
        revalidate();
        repaint();
        MovieUiWork.run(this, () -> bookingSystem.getParkingMap(showId), spaces -> {
            if (request != mapRequest) {
                return;
            }
            showSpaces(spaces);
        });
    }

    private void showSpaces(List<ParkingSpaceVO> spaces) {
        spacesHolder.removeAll();
        if (spaces == null) {
            spacesHolder.add(new JLabel("Could not load the parking spaces."), BorderLayout.NORTH);
        } else if (spaces.stream().noneMatch(ParkingSpaceVO::isFree)) {
            spacesHolder.add(new JLabel("No parking spaces left for this double feature."), BorderLayout.NORTH);
        } else {
            spacesHolder.add(new JLabel("One ticket per car covers both movies: " + UiSupport.money(spaces.get(0).getPriceText())
                    + " per parking space. Passengers are not counted."), BorderLayout.NORTH);
            JPanel grid = new JPanel(new GridLayout(0, 4));
            for (ParkingSpaceVO s : spaces) {
                JCheckBox box = new JCheckBox(s.getLabel() + (s.isFree() ? "" : " (taken)"));
                box.setEnabled(s.isFree());
                box.addActionListener(e -> updateSelection());
                boxes.put(box, s);
                grid.add(box);
            }
            JPanel gridHolder = new JPanel(new BorderLayout());
            gridHolder.add(grid, BorderLayout.NORTH);
            spacesHolder.add(gridHolder, BorderLayout.CENTER);
        }
        updateSelection();
        revalidate();
        repaint();
    }

    private List<ParkingSpaceVO> selected() {
        return boxes.entrySet().stream().filter(e -> e.getKey().isSelected()).map(Map.Entry::getValue).toList();
    }

    private void updateSelection() {
        List<ParkingSpaceVO> picked = selected();
        if (picked.isEmpty()) {
            selection.setText("Pick one or more parking spaces.");
            reserve.setEnabled(false);
            return;
        }
        BigDecimal total = picked.stream().map(p -> new BigDecimal(p.getPriceText())).reduce(BigDecimal.ZERO, BigDecimal::add);
        selection.setText("Spaces: " + String.join(", ", picked.stream().map(ParkingSpaceVO::getLabel).toList())
                + "   Total: " + UiSupport.money(total));
        reserve.setEnabled(showtime.isSellable());
    }

    private void reserve() {
        if (!reserve.isEnabled()) {
            return;
        }
        List<String> ids = selected().stream().map(ParkingSpaceVO::getSpaceId).toList();
        ParkingReservationDTO dto = new ParkingReservationDTO();
        dto.setCustomerId(navigator.getCurrentCustomerId());
        dto.setShowId(showtime.getShowId());
        dto.setSpaceIds(ids);
        reserve.setEnabled(false);
        MovieUiWork.run(this, () -> bookingSystem.reserveParkingSpaces(dto), booking -> {
            if (booking != null) {
                navigator.showCheckout(booking);
            }
            refresh();
        });
    }
}
