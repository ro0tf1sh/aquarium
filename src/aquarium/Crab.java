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

/** A crab on the sand: walks sideways, pauses, and lifts its claws when a fish comes close. */
final class Crab {
    double x, t, speed, pause, alarm; int dir = 1;

    void step(double dt, Tank tank) {
        t += dt;
        if (pause > 0) pause -= dt;
        else {
            x += dir * speed * dt;
            if (tank.rnd.nextDouble() < dt * 0.25) { pause = 1 + tank.rnd.nextDouble() * 5; if (tank.rnd.nextBoolean()) dir = -dir; speed = 14 + tank.rnd.nextDouble() * 22; }
        }
        if (x < 60) dir = 1; if (x > tank.W - 60) dir = -1;
        boolean near = false;
        for (Swimmer f : tank.loners) if (Math.abs(f.bx - x) < 150 && tank.bed(x) - f.by < 230) near = true;
        alarm += ((near ? 1 : 0) - alarm) * Math.min(1, dt * 3);
    }

    void paint(Graphics2D g, Color water, double dim, double bed) {
        double s = 20, walk = pause > 0 ? 0 : t * 9, f = Math.min(0.85, dim + 0.05);
        Color shell = Tank.mix(new Color(0x7a3526), water, f), leg = Tank.mix(new Color(0x5c261b), water, f), pale = Tank.mix(new Color(0xc9a58a), water, f);
        AffineTransform at = g.getTransform();
        g.translate(x, bed - s * 0.62);
        g.setStroke(new BasicStroke((float) (s * 0.13), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(leg);
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 4; k++) {
            double lift = Math.sin(walk + k * 1.6 + (side > 0 ? 0 : 1.2)) * 0.18, bx = side * s * (0.55 + k * 0.1), by = s * 0.05;
            double kx = bx + side * s * (0.55 + k * 0.08), ky = by - s * (0.25 + lift), fx = kx + side * s * 0.3, fy = s * 0.62;
            Path2D l = new Path2D.Double(); l.moveTo(bx, by); l.lineTo(kx, ky); l.lineTo(fx, fy); g.draw(l);
        }
        for (int side = -1; side <= 1; side += 2) {
            double a = -0.25 - alarm * 0.95 + Math.sin(t * 2 + side) * 0.05, ex = side * s * 0.75, ey = -s * 0.05;
            double hx = ex + side * Math.cos(a) * s * 0.8, hy = ey + Math.sin(a) * s * 0.8;
            g.setColor(leg); g.draw(new Line2D.Double(ex, ey, hx, hy));
            AffineTransform c = g.getTransform(); g.translate(hx, hy); g.rotate(side > 0 ? a : Math.PI - a);
            double open = 0.25 + alarm * 0.35 + 0.1 * Math.sin(t * 3 + side);
            g.setColor(shell); g.fill(new java.awt.geom.Arc2D.Double(-s * 0.1, -s * 0.34, s * 0.7, s * 0.68, Math.toDegrees(open), 360 - 2 * Math.toDegrees(open), java.awt.geom.Arc2D.PIE));
            g.setTransform(c);
        }
        g.setColor(shell); g.fill(new Ellipse2D.Double(-s, -s * 0.5, 2 * s, s * 1.05));
        g.setColor(pale); g.fill(new java.awt.geom.Arc2D.Double(-s * 0.8, -s * 0.2, 1.6 * s, s * 0.7, 200, 140, java.awt.geom.Arc2D.CHORD));
        g.setStroke(new BasicStroke((float) (s * 0.07))); g.setColor(leg);
        for (int side = -1; side <= 1; side += 2) {
            g.draw(new Line2D.Double(side * s * 0.3, -s * 0.42, side * s * 0.36, -s * 0.78));
            g.fill(new Ellipse2D.Double(side * s * 0.36 - s * 0.09, -s * 0.9, s * 0.18, s * 0.18));
        }
        g.setTransform(at);
    }
}
