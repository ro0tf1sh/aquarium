package aquarium;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** A guest that enters the picture, stays for a while and leaves again. */
interface Visitor extends Drawable {
    void step(double dt, Tank tank);
    boolean done();
    /** Something the school keeps away from: x, y, radius, force. Null if harmless. */
    default double[] scare() { return null; }
}
