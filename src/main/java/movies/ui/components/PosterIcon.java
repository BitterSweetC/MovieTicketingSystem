package movies.ui.components;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

// proxy for a poster image
public class PosterIcon implements Icon {
    private static final Map<String, Icon> CACHE = new HashMap<>();

    private final URL url;
    private final int width;
    private final int height;
    private Icon real;

    public PosterIcon(URL url, int width, int height) {
        this.url = url;
        this.width = width;
        this.height = height;
    }

    @Override
    public int getIconWidth() {
        return width;
    }

    @Override
    public int getIconHeight() {
        return height;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        if (real == null) {
            String key = url + "@" + width + "x" + height;
            real = CACHE.get(key);
            if (real == null) {
                real = load();
                CACHE.put(key, real);
            }
        }
        real.paintIcon(c, g, x, y);
    }

    // load the file and fit it to the frame
    private Icon load() {
        Image image = new ImageIcon(url).getImage();
        if (image.getWidth(null) <= 0 || image.getHeight(null) <= 0) {
            return new ImageIcon(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
        }
        return new ImageIcon(fillFrame(image, width, height));
    }

    // scale the image to cover the whole frame and trim what overflows, centred
    private static BufferedImage fillFrame(Image image, int width, int height) {
        double scale = Math.max((double) width / image.getWidth(null), (double) height / image.getHeight(null));
        int drawWidth = Math.max(1, (int) Math.ceil(image.getWidth(null) * scale));
        int drawHeight = Math.max(1, (int) Math.ceil(image.getHeight(null) * scale));
        // imageIcon wait until the scaled image is fully loaded
        Image scaled = new ImageIcon(image.getScaledInstance(drawWidth, drawHeight, Image.SCALE_SMOOTH)).getImage();
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        g.drawImage(scaled, (width - drawWidth) / 2, (height - drawHeight) / 2, null);
        g.dispose();
        return frame;
    }
}
