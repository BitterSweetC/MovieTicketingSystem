package movies.ui.components;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collections;
import movies.entity.vo.ParkingSpaceVO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * a drive-in lot: the screen at the top and the rows of parking spaces facing it.
 * Spaces are grouped into rows by the letters of their label (A01 → row A).
 * The first free spaces, one per car, are highlighted: they are the spaces the booking will take.
 */
public class ParkingLotView extends JPanel {
    private static final Color FREE = new Color(112, 117, 127);
    private static final Color TAKEN = new Color(48, 50, 56);
    private static final Color YOURS = new Color(247, 248, 250);

    private List<ParkingSpaceVO> spaces = Collections.emptyList();
    private String message = "Loading the parking area…";
    private int cars = 1;

    public ParkingLotView() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);
        rebuild();
    }

    /** show a new lot; pass null when the lot could not be loaded */
    public void setSpaces(List<ParkingSpaceVO> spaces, int cars) {
        this.spaces = spaces == null ? Collections.emptyList() : spaces;
        message = spaces == null ? "Could not load the parking area." : null;
        setCars(cars);
    }

    /** move the highlight to the first free space for each car */
    public void setCars(int cars) {
        this.cars = cars;
        rebuild();
    }

    public void showLoading() {
        spaces = Collections.emptyList();
        message = "Loading the parking area…";
        rebuild();
    }

    private void rebuild() {
        removeAll();
        Map<String, List<ParkingSpaceVO>> rows = new LinkedHashMap<>();
        int longest = 10;
        for (ParkingSpaceVO space : spaces) {
            String row = rowOf(space.getLabel());
            if (!rows.containsKey(row)) {
                rows.put(row, new ArrayList<>());
            }
            rows.get(row).add(space);
            longest = Math.max(longest, rows.get(row).size());
        }
        // the screen is a bar across the lot, as wide as the longest row
        JLabel screen = UiSupport.label("SCREEN", 11, Theme.MUTED, Font.BOLD);
        screen.setHorizontalAlignment(JLabel.CENTER);
        screen.setVerticalAlignment(JLabel.BOTTOM);
        screen.setBorder(BorderFactory.createMatteBorder(8, 0, 0, 0, new Color(214, 218, 226)));
        UiSupport.fixSize(screen, longest * 84 - 12, 30);
        add(screen);
        add(Box.createVerticalStrut(36));
        if (message != null) {
            add(UiSupport.label(message, 14, Theme.MUTED, Font.PLAIN));
        } else {
            Set<String> yours = new HashSet<>();
            int remaining = cars;
            for (ParkingSpaceVO space : spaces) {
                if (remaining == 0) {
                    break;
                }
                if (space.isFree()) {
                    yours.add(space.getSpaceId());
                    remaining--;
                }
            }
            // each space shows its own label (A01), so a row needs no letter of its own
            for (List<ParkingSpaceVO> row : rows.values()) {
                Component[] cells = new Component[row.size()];
                for (int i = 0; i < row.size(); i++) {
                    ParkingSpaceVO spot = row.get(i);
                    boolean selected = yours.contains(spot.getSpaceId());
                    cells[i] = space(spot.getLabel(), spot.isFree(), selected, 72, 44);
                }
                add(UiSupport.row(12, cells));
                add(Box.createVerticalStrut(12));
            }
            add(Box.createVerticalStrut(4));
            add(UiSupport.row(24, key(true, false, "Free"), key(false, false, "Taken"), key(true, true, yours.size() == 1 ? "Your car" : "Your cars")));
        }
        revalidate();
        repaint();
    }

    private static Box key(boolean free, boolean yours, String text) {
        return UiSupport.row(8, space("", free, yours, 18, 14), UiSupport.label(text, 13, Theme.MUTED, Font.PLAIN));
    }

    // free spaces are outlined, taken ones are dark, and the ones the cars will get are white
    private static JLabel space(String text, boolean free, boolean yours, int width, int height) {
        JLabel space = UiSupport.label(text, 13, yours ? new Color(17, 18, 21) : free ? Theme.MUTED : new Color(92, 96, 104), Font.BOLD);
        space.setHorizontalAlignment(JLabel.CENTER);
        space.setOpaque(yours || !free);
        space.setBackground(yours ? YOURS : TAKEN);
        space.setBorder(BorderFactory.createLineBorder(yours ? YOURS : free ? FREE : TAKEN));
        UiSupport.fixSize(space, width, height);
        return space;
    }

    // "A01" → "A"; a label with no letters forms one row of its own
    private static String rowOf(String label) {
        int end = 0;
        while (end < label.length() && Character.isLetter(label.charAt(end))) end++;
        return label.substring(0, end);
    }
}
