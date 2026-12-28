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

/** A find that sinks to the seabed, rests there for a while and is swallowed by the sand. */
abstract class Sinker implements Visitor {
    static final double Z = 0.3, S = 1 - 0.45 * Z;
    final double w, h, x0, wobble, stay; final int cells;
    double x, y, t, rest, alpha = 1;
    boolean landed, done;

    Sinker(double x, double wobble, double w, double h, double stay, int cells) {
        this.x0 = this.x = x; this.wobble = wobble; this.w = w * S; this.h = h * S; this.y = -this.h; this.stay = stay; this.cells = cells;
    }

    double angle() { return landed ? 0.1 : Math.sin(t * 0.9 + wobble) * 0.26; }
    @Override public double z() { return Z; }
    @Override public boolean done() { return done; }
    @Override public double[] scare() { return landed ? null : new double[] { x, y, 170, 5 }; }

    @Override public void step(double dt, Tank tank) {
        t += dt;
        if (!landed) {
            y += 30 * dt; x = x0 + Math.sin(t * 0.45 + wobble) * 60;
            double bed = tank.bed(x) - h * 0.42;
            if (y >= bed) { y = bed; landed = true; }
            if (tank.rnd.nextDouble() < dt * 3) tank.bubble(x + tank.rnd.nextGaussian() * w * 0.2, y, 2 + tank.rnd.nextDouble() * 4);
        } else {
            rest += dt;
            if (rest > stay) { alpha = Math.max(0, alpha - dt * 0.25); y += 9 * dt; if (alpha == 0) done = true; }
        }
    }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = Math.min(0.9, Z * 0.65 + dim + 0.1);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        behind(g, water, f);
        AffineTransform at = g.getTransform();
        g.translate(x, y); g.rotate(angle());
        Pix.draw(g, w + 2, h + 2, cells, gg -> body(gg, water, f));
        g.setTransform(at);
        g.setComposite(old);
    }

    /** Drawn before the body, in tank coordinates. */
    void behind(Graphics2D g, Color water, double f) { }
    /** The body, centred on the origin. */
    abstract void body(Graphics2D g, Color water, double f);
}
