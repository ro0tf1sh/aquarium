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

/** A sea turtle, rowing with its long front flippers. */
final class Turtle extends Drifter {
    Turtle(Tank tank) { super(tank, 220 + tank.rnd.nextDouble() * 380, 24, 0.2 + tank.rnd.nextDouble() * 0.35, 260); }

    @Override public void step(double dt, Tank tank) { super.step(dt, tank); y = y0 + Math.sin(t * 0.35) * 40 - Math.sin(t * 1.6) * 6; }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = Math.min(0.9, z * 0.7 + dim), s = 62 * (1 - 0.45 * z), flap = Math.sin(t * 1.6);
        Color shell = Tank.mix(new Color(0x3b4330), water, f), plate = Tank.mix(new Color(0x586146), water, f), skin = Tank.mix(new Color(0x6d7a5c), water, f),
              mark = Tank.mix(new Color(0x2a3122), water, f), under = Tank.mix(new Color(0xb9b48f), water, f);
        AffineTransform at = g.getTransform();
        g.translate(x, y); g.scale(dir(), 1); g.rotate(-0.06 + 0.04 * flap);
        // far flippers, tail, head
        g.setColor(Tank.mix(skin, water, 0.35)); g.fill(flipper(0.55 * s, 0.12 * s, 1.5 * s, 0.9 - flap * 0.55)); g.fill(flipper(-0.85 * s, 0.14 * s, 0.6 * s, 2.3 + flap * 0.2));
        g.setColor(skin);
        Path2D head = new Path2D.Double(); head.moveTo(0.85 * s, -0.1 * s); head.curveTo(1.2 * s, -0.42 * s, 1.72 * s, -0.36 * s, 1.74 * s, -0.08 * s);
        head.curveTo(1.72 * s, 0.14 * s, 1.3 * s, 0.2 * s, 0.85 * s, 0.22 * s); head.closePath(); g.fill(head);
        g.setColor(mark); g.fill(new Ellipse2D.Double(1.45 * s, -0.22 * s, 0.09 * s, 0.09 * s));
        g.setStroke(new BasicStroke((float) (s * 0.02))); g.draw(new Line2D.Double(1.56 * s, 0.03 * s, 1.73 * s, -0.02 * s));
        // shell: flat below, domed above
        Path2D belly = new Path2D.Double(); belly.moveTo(-1.05 * s, 0.04 * s); belly.curveTo(-0.7 * s, 0.42 * s, 0.7 * s, 0.42 * s, 1.0 * s, 0.04 * s); belly.closePath();
        g.setColor(under); g.fill(belly);
        Path2D dome = new Path2D.Double(); dome.moveTo(-1.1 * s, 0.06 * s); dome.curveTo(-0.9 * s, -0.78 * s, 0.75 * s, -0.82 * s, 1.05 * s, 0.06 * s); dome.closePath();
        g.setColor(shell); g.fill(dome);
        g.setColor(plate);
        for (int k = 0; k < 4; k++) {
            double cx = (-0.68 + k * 0.42) * s, top = -0.34 * s - 0.1 * s * Math.sin(k * 1.1 + 0.6);
            Path2D p = new Path2D.Double(); p.moveTo(cx - 0.17 * s, -0.08 * s); p.lineTo(cx - 0.12 * s, top); p.lineTo(cx + 0.12 * s, top); p.lineTo(cx + 0.17 * s, -0.08 * s); p.closePath(); g.fill(p);
        }
        // near flippers
        g.setColor(skin); g.fill(flipper(0.5 * s, 0.16 * s, 1.6 * s, 1.0 + flap * 0.6)); g.fill(flipper(-0.8 * s, 0.18 * s, 0.65 * s, 2.4 - flap * 0.2));
        g.setTransform(at);
    }

    private static Path2D flipper(double ox, double oy, double len, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle), px = -s, py = c;
        Path2D p = new Path2D.Double(); p.moveTo(ox, oy);
        p.quadTo(ox + c * len * 0.45 + px * len * 0.22, oy + s * len * 0.45 + py * len * 0.22, ox + c * len, oy + s * len);
        p.quadTo(ox + c * len * 0.5 - px * len * 0.12, oy + s * len * 0.5 - py * len * 0.12, ox, oy);
        p.closePath(); return p;
    }
}
