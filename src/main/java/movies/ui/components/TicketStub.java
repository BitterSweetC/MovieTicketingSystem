package movies.ui.components;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * A paper cinema ticket: blue card, a half-circle bite out of the top and bottom edge, and a
 * dashed tear line between the main part and the stub on the right.
 */
public final class TicketStub extends JComponent {

    private static final int STUB_WIDTH = 130;
    private static final int NOTCH = 12;

    private final String heading;
    private final String detail;
    private final String stubLabel;
    private final String stubValue;

    public TicketStub(String heading, String detail, String stubLabel, String stubValue) {
        this.heading = heading;
        this.detail = detail;
        this.stubLabel = stubLabel;
        this.stubValue = stubValue;
        setPreferredSize(new Dimension(540, 110));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int tearX = width - STUB_WIDTH;

        // The ticket shape: a rounded card minus a circle centred on the top and bottom edge at the tear line.
        Area ticket = new Area(new RoundRectangle2D.Float(0, 0, width, height, 14, 14));
        ticket.subtract(new Area(new Ellipse2D.Float(tearX - NOTCH, -NOTCH, NOTCH * 2, NOTCH * 2)));
        ticket.subtract(new Area(new Ellipse2D.Float(tearX - NOTCH, height - NOTCH, NOTCH * 2, NOTCH * 2)));
        g.setColor(Theme.ACCENT);
        g.fill(ticket);

        float[] dashes = {5f, 5f};
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dashes, 0f));
        g.setColor(new Color(28, 73, 116));
        g.drawLine(tearX, NOTCH + 4, tearX, height - NOTCH - 4);

        g.setColor(Theme.ON_ACCENT);
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g.drawString(heading, 22, 34);
        g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        g.drawString(detail, 22, 58);

        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        drawCentred(g, stubLabel, tearX, width, 40);
        g.setFont(getFont().deriveFont(Font.BOLD, 22f));
        drawCentred(g, stubValue, tearX, width, 72);
        g.dispose();
    }

    private static void drawCentred(Graphics2D g, String text, int left, int right, int baseline) {
        FontMetrics metrics = g.getFontMetrics();
        int x = left + (right - left - metrics.stringWidth(text)) / 2;
        g.drawString(text, x, baseline);
    }
}
