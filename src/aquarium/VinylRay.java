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

/** A long-playing record that glides through the water like a ray. */
final class VinylRay extends Drifter {
    VinylRay(Tank tank) { super(tank, 250 + tank.rnd.nextDouble() * 350, 34, 0.15 + tank.rnd.nextDouble() * 0.3, 260); }

    @Override public void step(double dt, Tank tank) { super.step(dt, tank); y = y0 + Math.sin(t * 0.5) * 70; }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = Math.min(0.9, z * 0.7 + dim), r = 95 * (1 - 0.45 * z), tilt = 0.30 + 0.05 * Math.sin(t * 0.5);
        AffineTransform at = g.getTransform();
        g.translate(x, y); g.rotate(Math.cos(t * 0.5) * 0.18 * dir());
        // tail: a thin line trailing behind
        Path2D tail = new Path2D.Double(); tail.moveTo(-dir() * r * 0.9, 0);
        for (int i = 1; i <= 10; i++) tail.lineTo(-dir() * (r * 0.9 + i * r * 0.14), Math.sin(t * 2 - i * 0.6) * r * 0.05 * i / 4.0);
        g.setStroke(new BasicStroke((float) (r * 0.02), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(Tank.mix(new Color(0x0c0d10), water, f)); g.draw(tail);
        Pix.draw(g, 2.2 * r, 1.2 * r, 54, gg -> {
            int m = 48; Path2D disc = new Path2D.Double();
            for (int i = 0; i <= m; i++) {
                double a = i * 2 * Math.PI / m, cx = Math.cos(a), wave = Math.sin(t * 2.4 - Math.abs(cx) * 3.2) * 0.2 * cx * cx;   // the rim beats like wings
                double px = cx * r, py = Math.sin(a) * r * tilt - wave * r;
                if (i == 0) disc.moveTo(px, py); else disc.lineTo(px, py);
            }
            disc.closePath(); gg.setColor(Tank.mix(new Color(0x0c0d10), water, f)); gg.fill(disc);
            gg.setStroke(new BasicStroke((float) (r * 0.008)));
            for (int k = 0; k < 7; k++) { double q = r * (0.42 + k * 0.075); gg.setColor(Tank.mix(new Color(0x3a3d46), water, f)); gg.draw(new Ellipse2D.Double(-q, -q * tilt, 2 * q, 2 * q * tilt)); }
            double q = r * 0.3; gg.setColor(Tank.mix(new Color(0xb6452c), water, f)); gg.fill(new Ellipse2D.Double(-q, -q * tilt, 2 * q, 2 * q * tilt));
            q = r * 0.035; gg.setColor(Tank.mix(new Color(0x0c0d10), water, f)); gg.fill(new Ellipse2D.Double(-q, -q * tilt, 2 * q, 2 * q * tilt));
            gg.setColor(new Color(1f, 1f, 1f, (float) (0.10 * (1 - f)))); gg.fill(new java.awt.geom.Arc2D.Double(-r * 0.92, -r * 0.92 * tilt, r * 1.84, r * 1.84 * tilt, 20 + t * 8, 28, java.awt.geom.Arc2D.PIE));
        });
        g.setTransform(at);
    }
}
