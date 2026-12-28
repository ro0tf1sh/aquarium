package aquarium;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Finds from another era may be drawn through a coarse grid of picture elements. */
final class Pix {
    static boolean on;

    /** Draws a body that is w by h units large and centred on the origin, glossy or as picture elements. */
    static void draw(Graphics2D g, double w, double h, int cells, Consumer<Graphics2D> body) {
        if (!on) { body.accept(g); return; }
        int iw = cells, ih = Math.max(2, (int) Math.round(cells * h / w));
        BufferedImage img = new BufferedImage(iw, ih, BufferedImage.TYPE_INT_ARGB);
        Graphics2D ig = img.createGraphics(); ig.translate(iw / 2.0, ih / 2.0); ig.scale(iw / w, iw / w); body.accept(ig); ig.dispose();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double k = w / iw;
        g.drawImage(img, new AffineTransform(k, 0, 0, k, -w / 2, -k * ih / 2), null);
    }
}
