package movies.ui.components;

import javax.swing.ImageIcon;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.nio.file.Path;

/**
 * A soft, blurred movie poster behind a screen, darkened so the text on top stays readable.
 * With no poster it paints the plain background. The finished picture is cached and only
 * redrawn when the size or the poster changes.
 */
public final class PosterBackdrop {

    // How much of the poster shows through by default, and how small it is shrunk to blur it.
    private static final float DEFAULT_POSTER_ALPHA = 0.20f;
    private static final int BLUR_WIDTH = 48;

    private final Color background;
    private final float posterAlpha;
    private BufferedImage poster;
    private BufferedImage cache;

    public PosterBackdrop(Color background) {
        this(background, DEFAULT_POSTER_ALPHA);
    }

    // posterAlpha: 0 hides the poster, 1 shows it at full strength.
    public PosterBackdrop(Color background, float posterAlpha) {
        this.background = background;
        this.posterAlpha = posterAlpha;
    }

    // Takes a poster file name from src/main/resources/posters; a blank or unknown name shows no poster.
    public void setPosterFile(String file) {
        Image image = load(file);
        poster = image == null ? null : blurred(image);
        cache = null;
    }

    public void paint(Graphics graphics, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (cache == null || cache.getWidth() != width || cache.getHeight() != height) {
            cache = render(width, height);
        }
        graphics.drawImage(cache, 0, 0, null);
    }

    private BufferedImage render(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, width, height);
        if (poster != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, posterAlpha));
            drawCover(g, poster, width, height);
            g.setComposite(AlphaComposite.SrcOver);
            // Darker on the left, where the titles are, and towards the bottom.
            g.setPaint(new GradientPaint(0, 0, withAlpha(150), width, 0, withAlpha(40)));
            g.fillRect(0, 0, width, height);
            g.setPaint(new GradientPaint(0, height * 0.55f, withAlpha(0), 0, height, withAlpha(170)));
            g.fillRect(0, 0, width, height);
        }
        g.dispose();
        return image;
    }

    // Scales the poster to fill the whole area and crops the overflow, centred.
    private static void drawCover(Graphics2D g, BufferedImage poster, int w, int h) {
        double scale = Math.max((double) w / poster.getWidth(), (double) h / poster.getHeight());
        int drawW = (int) Math.ceil(poster.getWidth() * scale);
        int drawH = (int) Math.ceil(poster.getHeight() * scale);
        g.drawImage(poster, (w - drawW) / 2, (h - drawH) / 2, drawW, drawH, null);
    }

    // Shrinking the poster to a few dozen pixels and growing it back gives a cheap blur. Both
    // directions go in steps of two, so the result is smooth instead of blocky.
    private static BufferedImage blurred(Image image) {
        int w = image.getWidth(null);
        int h = image.getHeight(null);
        int smallH = Math.max(1, BLUR_WIDTH * h / w);
        BufferedImage result = scale(image, BLUR_WIDTH * 4, smallH * 4);
        result = scale(result, BLUR_WIDTH, smallH);
        for (int i = 0; i < 4; i++) {
            result = scale(result, result.getWidth() * 2, result.getHeight() * 2);
        }
        return result;
    }

    private static BufferedImage scale(Image image, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(image, 0, 0, width, height, null);
        g.dispose();
        return result;
    }

    private static Image load(String file) {
        if (file == null || file.isBlank() || !file.equals(Path.of(file).getFileName().toString())) {
            return null;
        }
        URL url = PosterBackdrop.class.getResource("/posters/" + file);
        if (url == null) {
            return null;
        }
        ImageIcon icon = new ImageIcon(url);
        return icon.getIconWidth() > 0 ? icon.getImage() : null;
    }

    private Color withAlpha(int alpha) {
        return new Color(background.getRed(), background.getGreen(), background.getBlue(), alpha);
    }
}
