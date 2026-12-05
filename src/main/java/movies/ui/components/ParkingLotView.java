package movies.ui.components;

import movies.entity.vo.ParkingSpaceVO;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A drawing of a drive-in lot: the screen at the top and the rows of parking spaces facing it.
 * Spaces are grouped into rows by the letters of their label (A01 → row A).
 * The first free spaces, one per car, are highlighted: they are the spaces the booking will take.
 */
public class ParkingLotView extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int WIDTH = 1030;
    private static final int SPACE_WIDTH = 72;
    private static final int SPACE_HEIGHT = 44;
    private static final int GAP = 12;
    private static final int ROW_LABEL_WIDTH = 40;
    private static final int SCREEN_TOP = 8;
    private static final int SCREEN_HEIGHT = 30;
    private static final int ROWS_TOP = 84;
    private static final int LEGEND_HEIGHT = 46;

    private static final Color SCREEN = new Color(214, 218, 226);
    private static final Color FREE_BORDER = new Color(112, 117, 127);
    private static final Color FREE_TEXT = new Color(178, 183, 193);
    private static final Color TAKEN_FILL = new Color(48, 50, 56);
    private static final Color TAKEN_TEXT = new Color(92, 96, 104);
    private static final Color YOURS_FILL = new Color(247, 248, 250);
    private static final Color YOURS_TEXT = new Color(17, 18, 21);

    private transient Map<String, List<ParkingSpaceVO>> rows = new LinkedHashMap<>();
    private transient Set<String> yourSpaceIds = new HashSet<>();
    private transient List<ParkingSpaceVO> spaces = List.of();
    private String message = "Loading the parking area…";

    public ParkingLotView() {
        setOpaque(false);
        resize();
    }

    /** Shows a new lot. Pass null when the lot could not be loaded. */
    public void setSpaces(List<ParkingSpaceVO> spaces, int cars) {
        this.spaces = spaces == null ? List.of() : spaces;
        message = spaces == null ? "Could not load the parking area." : null;
        rows = new LinkedHashMap<>();
        for (ParkingSpaceVO space : this.spaces) {
            String row = rowOf(space.getLabel());
            rows.computeIfAbsent(row, key -> new ArrayList<>()).add(space);
        }
        setCars(cars);
        resize();
    }

    /** Moves the highlight to the first free space for each car. */
    public void setCars(int cars) {
        yourSpaceIds = new HashSet<>();
        for (ParkingSpaceVO space : spaces) {
            if (yourSpaceIds.size() >= cars) break;
            if (space.isFree()) yourSpaceIds.add(space.getSpaceId());
        }
        repaint();
    }

    public void showLoading() {
        spaces = List.of();
        rows = new LinkedHashMap<>();
        yourSpaceIds = new HashSet<>();
        message = "Loading the parking area…";
        resize();
    }

    // "A01" → "A"; a label with no letters forms one row of its own.
    private static String rowOf(String label) {
        int end = 0;
        while (end < label.length() && Character.isLetter(label.charAt(end))) end++;
        return end == 0 ? "" : label.substring(0, end);
    }

    private void resize() {
        int rowCount = Math.max(rows.size(), 1);
        int height = ROWS_TOP + rowCount * (SPACE_HEIGHT + GAP) + LEGEND_HEIGHT;
        Dimension size = new Dimension(WIDTH, height);
        setMinimumSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paintScreen(g);
        if (message != null) {
            g.setColor(FREE_TEXT);
            g.setFont(getFont().deriveFont(Font.PLAIN, 14f));
            g.drawString(message, ROW_LABEL_WIDTH, ROWS_TOP + 20);
        } else {
            paintRows(g);
            paintLegend(g, ROWS_TOP + rows.size() * (SPACE_HEIGHT + GAP) + 14);
        }
        g.dispose();
    }

    // The screen is a wide bar across the lot, the same width as the longest row.
    private void paintScreen(Graphics2D g) {
        int longest = 10;
        for (List<ParkingSpaceVO> row : rows.values()) longest = Math.max(longest, row.size());
        int screenWidth = longest * (SPACE_WIDTH + GAP) - GAP;
        int left = ROW_LABEL_WIDTH;
        g.setColor(SCREEN);
        g.fillRoundRect(left, SCREEN_TOP, screenWidth, 8, 8, 8);
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g.setColor(FREE_TEXT);
        String text = "SCREEN";
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, left + (screenWidth - metrics.stringWidth(text)) / 2, SCREEN_TOP + SCREEN_HEIGHT);
    }

    private void paintRows(Graphics2D g) {
        int y = ROWS_TOP;
        for (Map.Entry<String, List<ParkingSpaceVO>> row : rows.entrySet()) {
            g.setFont(getFont().deriveFont(Font.BOLD, 14f));
            g.setColor(FREE_TEXT);
            g.drawString(row.getKey(), 8, y + SPACE_HEIGHT / 2 + 5);
            int x = ROW_LABEL_WIDTH;
            for (ParkingSpaceVO space : row.getValue()) {
                paintSpace(g, space, x, y);
                x += SPACE_WIDTH + GAP;
            }
            y += SPACE_HEIGHT + GAP;
        }
    }

    private void paintSpace(Graphics2D g, ParkingSpaceVO space, int x, int y) {
        boolean yours = yourSpaceIds.contains(space.getSpaceId());
        Color text;
        if (yours) {
            g.setColor(YOURS_FILL);
            g.fillRoundRect(x, y, SPACE_WIDTH, SPACE_HEIGHT, 8, 8);
            text = YOURS_TEXT;
        } else if (space.isFree()) {
            g.setColor(FREE_BORDER);
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x, y, SPACE_WIDTH, SPACE_HEIGHT, 8, 8);
            text = FREE_TEXT;
        } else {
            g.setColor(TAKEN_FILL);
            g.fillRoundRect(x, y, SPACE_WIDTH, SPACE_HEIGHT, 8, 8);
            text = TAKEN_TEXT;
        }
        g.setFont(getFont().deriveFont(Font.BOLD, 13f));
        g.setColor(text);
        FontMetrics metrics = g.getFontMetrics();
        String label = space.getLabel();
        g.drawString(label, x + (SPACE_WIDTH - metrics.stringWidth(label)) / 2,
                y + (SPACE_HEIGHT + metrics.getAscent()) / 2 - 2);
    }

    private void paintLegend(Graphics2D g, int y) {
        int x = ROW_LABEL_WIDTH;
        x = paintLegendItem(g, x, y, "Free", FREE_BORDER, false);
        x = paintLegendItem(g, x, y, "Taken", TAKEN_FILL, true);
        paintLegendItem(g, x, y, "Your car" + (yourSpaceIds.size() == 1 ? "" : "s"), YOURS_FILL, true);
    }

    private int paintLegendItem(Graphics2D g, int x, int y, String text, Color color, boolean filled) {
        g.setColor(color);
        if (filled) {
            g.fillRoundRect(x, y, 18, 14, 4, 4);
        } else {
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x, y, 18, 14, 4, 4);
        }
        g.setFont(getFont().deriveFont(Font.PLAIN, 13f));
        g.setColor(FREE_TEXT);
        g.drawString(text, x + 26, y + 12);
        return x + 26 + g.getFontMetrics().stringWidth(text) + 30;
    }
}
