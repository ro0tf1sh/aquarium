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
        g.setColor(shell); g.fill(arc(s, 1, 1));
        // the big plates sit inside a darker rim, as on a real shell
        g.setColor(plate); g.fill(arc(s, 0.88, 0.8));
        g.setStroke(new BasicStroke((float) (s * 0.022), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(mark);
        Path2D seams = new Path2D.Double();
        seams.append(arc(s, 0.88, 0.8), false);
        // seam between the row along the spine and the plates on the flank
        double[] a0 = on(s, 0.88, 0.42, 0.06), a1 = on(s, 0.88, 0.42, 0.94);
        seams.moveTo(a0[0], a0[1]);
        for (int k = 1; k <= 12; k++) { double[] q = on(s, 0.88, 0.42, 0.06 + 0.88 * k / 12.0); seams.lineTo(q[0], q[1]); }
        // cross seams: short ones on the spine row, long ones down the flank, set off against each other
        for (int k = 1; k < 5; k++) { double[] u = on(s, 0.88, 0.8, k / 5.0), v = on(s, 0.88, 0.42, k / 5.0); seams.moveTo(u[0], u[1]); seams.lineTo(v[0], v[1]); }
        for (int k = 0; k < 4; k++) { double tt = (k + 0.5) / 4.0; double[] u = on(s, 0.88, 0.42, 0.06 + 0.88 * tt), v = on(s, 0.88, 0.02, 0.1 + 0.8 * tt); seams.moveTo(u[0], u[1]); seams.lineTo(v[0], v[1]); }
        // small plates around the rim
        for (int k = 1; k < 12; k++) { double[] u = on(s, 1, 1, k / 12.0), v = on(s, 0.88, 0.8, k / 12.0); seams.moveTo(u[0], u[1]); seams.lineTo(v[0], v[1]); }
        g.draw(seams);
        // light falling on the top of the dome
        Path2D shine = new Path2D.Double(); double[] h0 = on(s, 0.8, 0.9, 0.3); shine.moveTo(h0[0], h0[1]);
        for (int k = 1; k <= 8; k++) { double[] q = on(s, 0.8, 0.9, 0.3 + 0.4 * k / 8.0); shine.lineTo(q[0], q[1]); }
        g.setStroke(new BasicStroke((float) (s * 0.05), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color hi = Tank.mix(new Color(0x9aa67e), water, f); g.setColor(new Color(hi.getRed(), hi.getGreen(), hi.getBlue(), 70)); g.draw(shine);
        // near flippers
        g.setColor(skin); g.fill(flipper(0.5 * s, 0.16 * s, 1.6 * s, 1.0 + flap * 0.6)); g.fill(flipper(-0.8 * s, 0.18 * s, 0.65 * s, 2.4 - flap * 0.2));
        g.setTransform(at);
    }

    /** Point on the dome, shrunk towards the middle of its base: sx sideways, sy in height, t from tail (0) to neck (1). */
    private static double[] on(double s, double sx, double sy, double t) {
        double u = 1 - t, x = u * u * u * -1.1 + 3 * u * u * t * -0.9 + 3 * u * t * t * 0.75 + t * t * t * 1.05, y = 3 * u * u * t * -0.84 + 3 * u * t * t * -0.88;
        return new double[] { (-0.025 + (x + 0.025) * sx) * s, (0.06 + y * sy) * s };
    }

    private static Path2D arc(double s, double sx, double sy) {
        Path2D p = new Path2D.Double(); double[] q = on(s, sx, sy, 0); p.moveTo(q[0], q[1]);
        for (int k = 1; k <= 24; k++) { q = on(s, sx, sy, k / 24.0); p.lineTo(q[0], q[1]); }
        p.closePath(); return p;
    }

    private static Path2D flipper(double ox, double oy, double len, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle), px = -s, py = c;
        Path2D p = new Path2D.Double(); p.moveTo(ox, oy);
        p.quadTo(ox + c * len * 0.45 + px * len * 0.22, oy + s * len * 0.45 + py * len * 0.22, ox + c * len, oy + s * len);
        p.quadTo(ox + c * len * 0.5 - px * len * 0.12, oy + s * len * 0.5 - py * len * 0.12, ox, oy);
        p.closePath(); return p;
    }
}
