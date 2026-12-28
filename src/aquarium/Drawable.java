package aquarium;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Anything that is drawn at a certain depth. */
interface Drawable {
    double z();
    void paint(Graphics2D g, Color water, double dim);
}
