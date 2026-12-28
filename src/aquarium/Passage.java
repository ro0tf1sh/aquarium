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

/** A large swimmer that crosses the tank once. */
final class Passage implements Visitor {
    final Swimmer s; private final double level, radius, force; private boolean done;

    Passage(Swimmer s, double radius, double force) { this.s = s; this.level = s.by; this.radius = radius; this.force = force; }

    @Override public void step(double dt, Tank tank) {
        s.step(dt, s.vx > 0 ? 5 : -5, (level + Math.sin(tank.t * 0.22) * 55 - s.by) * 0.25 - s.vy);
        double out = 300 + s.seg * s.n;
        if (s.bx < -out - 300 || s.bx > tank.W + out + 300) done = true;
    }
    @Override public boolean done() { return done; }
    @Override public double z() { return s.z; }
    @Override public double[] scare() { return new double[] { s.bx, s.by, radius, force }; }
    @Override public void paint(Graphics2D g, Color water, double dim) { s.paint(g, water, dim); }
}
