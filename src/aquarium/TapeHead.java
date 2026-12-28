package aquarium;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** A tape head, lying on the sand like a shell. */
final class TapeHead extends Sinker {
    TapeHead(double x, double wobble) { super(x, wobble, 62, 50, 35, 26); }

    @Override void body(Graphics2D g, Color water, double f) {
        double W = w, H = h;
        g.setColor(Tank.mix(new Color(0x5c6068), water, f)); g.fill(new RoundRectangle2D.Double(-W / 2, -H * 0.1, W, H * 0.6, 6, 6));
        Path2D face = new Path2D.Double(); face.moveTo(-W * 0.36, -H * 0.1); face.curveTo(-W * 0.3, -H * 0.62, W * 0.3, -H * 0.62, W * 0.36, -H * 0.1); face.closePath();
        g.setColor(Tank.mix(new Color(0xc9ced6), water, f)); g.fill(face);
        g.setStroke(new BasicStroke(1.4f)); g.setColor(Tank.mix(new Color(0x15181c), water, f)); g.draw(new Line2D.Double(0, -H * 0.5, 0, -H * 0.12));
        g.setColor(Tank.mix(new Color(0xb8862f), water, f));
        for (int k = -1; k <= 1; k++) g.fill(new Rectangle2D.Double(k * W * 0.22 - 2, H * 0.5, 4, H * 0.16));
    }
}
