package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** A corked bottle with a note inside, riding the surface. */
final class Bottle extends Drifter {
    Bottle(Tank tank) { super(tank, 40, 16, 0.1, 120); }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = Math.min(0.8, z * 0.7 + dim), s = 30;
        AffineTransform at = g.getTransform();
        g.translate(x, y + 6 * Math.sin(x * 0.012 + t * 0.8) + 3 * Math.sin(x * 0.031 - t * 1.3)); g.rotate(-0.5 * dir() + Math.sin(t * 1.1) * 0.12); g.scale(dir(), 1);
        g.setColor(Tank.mix(new Color(0xe8dcc0), water, f)); g.fill(new RoundRectangle2D.Double(-s * 0.9, -s * 0.2, s * 1.2, s * 0.4, 4, 4));
        Path2D glass = new Path2D.Double(); glass.moveTo(-s * 1.2, -s * 0.38); glass.lineTo(s * 0.6, -s * 0.38); glass.quadTo(s * 0.95, -s * 0.36, s * 1.1, -s * 0.16);
        glass.lineTo(s * 1.7, -s * 0.16); glass.lineTo(s * 1.7, s * 0.16); glass.lineTo(s * 1.1, s * 0.16); glass.quadTo(s * 0.95, s * 0.36, s * 0.6, s * 0.38); glass.lineTo(-s * 1.2, s * 0.38);
        glass.quadTo(-s * 1.4, 0, -s * 1.2, -s * 0.38); glass.closePath();
        Color gl = Tank.mix(new Color(0x7fd0b8), water, f);
        g.setColor(new Color(gl.getRed(), gl.getGreen(), gl.getBlue(), 95)); g.fill(glass);
        g.setStroke(new BasicStroke(1.2f)); g.setColor(new Color(gl.getRed(), gl.getGreen(), gl.getBlue(), 200)); g.draw(glass);
        g.setColor(Tank.mix(new Color(0x9c6b3c), water, f)); g.fill(new RoundRectangle2D.Double(s * 1.62, -s * 0.2, s * 0.3, s * 0.4, 3, 3));
        g.setTransform(at);
    }
}
