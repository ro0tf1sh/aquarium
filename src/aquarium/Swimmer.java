package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * A fish-like body built from a chain of joints. The head is steered, every
 * other joint follows its predecessor at a fixed distance, and the outline is
 * drawn around the chain. Bending in turns comes for free.
 */
final class Swimmer {
    enum Kind { FISH, WHALE }

    final Kind kind;
    final int n;
    final double[] x, y;
    final double size, seg, z;
    final Color body, fin, belly;
    boolean glow;
    double bx, by, vx, vy, minSpeed, maxSpeed, maxTurn = 3, phase, flip = 1, wander;

    Swimmer(Kind kind, double bx, double by, double vx, double size, double z, Color body, Color fin, Color belly) {
        this.kind = kind;
        this.n = kind == Kind.WHALE ? 16 : 10;
        this.size = size * (1 - 0.45 * z);
        this.seg = this.size * (kind == Kind.WHALE ? 7.5 : 5.0) / (n - 1);
        this.z = z;
        this.body = body; this.fin = fin; this.belly = belly;
        this.bx = bx; this.by = by; this.vx = vx;
        this.flip = vx >= 0 ? 1 : -1;
        x = new double[n]; y = new double[n];
        for (int i = 0; i < n; i++) { x[i] = bx - Math.signum(vx == 0 ? 1 : vx) * i * seg; y[i] = by; }
    }

    /** Lay the body out straight, heading left (-1) or right (1). */
    void reset(double nbx, double nby, int dir, double speed) {
        bx = nbx; by = nby; vx = dir * speed; vy = 0; flip = dir;
        for (int i = 0; i < n; i++) { x[i] = bx - dir * i * seg; y[i] = by; }
    }

    void step(double dt, double ax, double ay) {
        double before = Math.atan2(vy, vx);
        vx += ax * dt; vy += ay * dt;
        double sp = Math.hypot(vx, vy);
        // a body cannot spin on the spot: limit how fast the heading may change
        double turn = Math.atan2(vy, vx) - before;
        turn = Math.atan2(Math.sin(turn), Math.cos(turn));
        double lim = Math.min(maxTurn, Math.max(minSpeed, Math.min(maxSpeed, sp)) / (seg * (n - 1) * 0.75)) * dt;   // turning circle wider than the body
        if (Math.abs(turn) > lim) { double a = before + Math.signum(turn) * lim; vx = Math.cos(a) * sp; vy = Math.sin(a) * sp; }
        double cl = Math.max(minSpeed, Math.min(maxSpeed, sp));
        if (sp < 1e-6) { vx = cl; vy = 0; } else { vx *= cl / sp; vy *= cl / sp; }
        bx += vx * dt; by += vy * dt;
        phase += dt * (1.5 + 2.0 * cl / size);
        double hx = vx / cl, hy = vy / cl;
        double off = Math.sin(phase) * size * (kind == Kind.WHALE ? 0.10 : 0.22);
        x[0] = bx - hy * off; y[0] = by + hx * off;
        for (int i = 1; i < n; i++) {
            double dx = x[i] - x[i - 1], dy = y[i] - y[i - 1];
            double d = Math.hypot(dx, dy);
            if (d < 1e-9) { dx = -hx; dy = -hy; d = 1; }
            x[i] = x[i - 1] + dx / d * seg; y[i] = y[i - 1] + dy / d * seg;
        }
        flip += ((hx >= 0 ? 1 : -1) - flip) * Math.min(1, dt * 4);
    }

    private double width(double t) {
        double e = kind == Kind.WHALE ? 0.55 : 0.7, tail = kind == Kind.WHALE ? 0.07 : 0.12;
        return size * (tail + (1 - tail) * Math.sin(Math.PI * Math.pow((kind == Kind.WHALE ? 0.08 : 0.07) + 0.92 * t, e)));
    }

    void paint(Graphics2D g, Color water, double dim) {
        double fade = Math.min(0.92, z * 0.7 + dim), up = flip >= 0 ? 1 : -1, side = Math.abs(flip);
        Color cBack = Tank.mix(body, water, fade), cFin = Tank.mix(fin, water, fade), cBelly = Tank.mix(belly, water, fade);
        double[] dx = new double[n], dy = new double[n], nx = new double[n], ny = new double[n], w = new double[n];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            double ex = x[a] - x[b], ey = y[a] - y[b], d = Math.hypot(ex, ey);
            dx[i] = ex / d; dy[i] = ey / d;
            nx[i] = dy[i] * up; ny[i] = -dx[i] * up;          // points to the fish's back
            w[i] = width(i / (double) (n - 1));
        }
        int last = n - 1;
        Color finFill = new Color(cFin.getRed(), cFin.getGreen(), cFin.getBlue(), 150), ray = new Color(cBelly.getRed(), cBelly.getGreen(), cBelly.getBlue(), 55);
        g.setStroke(new BasicStroke((float) Math.max(0.5, size * 0.035)));

        // tail fin: translucent, with fine rays, swaying a little behind the body wave
        double tx = -dx[last], ty = -dy[last];
        double sway = Math.sin(phase - 1.6) * (kind == Kind.WHALE ? 0.18 : 0.3);
        double open = kind == Kind.WHALE ? 0.3 : 0.5, len = size * (kind == Kind.WHALE ? 1.5 : 1.9);
        Path2D tail = new Path2D.Double();
        tail.moveTo(x[last] + nx[last] * w[last], y[last] + ny[last] * w[last]);
        double[] t1 = rot(tx, ty, sway + open), t2 = rot(tx, ty, sway - open), tm = rot(tx, ty, sway);
        tail.quadTo(x[last] + t1[0] * len * 0.55, y[last] + t1[1] * len * 0.55, x[last] + t1[0] * len, y[last] + t1[1] * len);
        tail.quadTo(x[last] + tm[0] * len * 0.55, y[last] + tm[1] * len * 0.55, x[last] + t2[0] * len, y[last] + t2[1] * len);
        tail.quadTo(x[last] + t2[0] * len * 0.55, y[last] + t2[1] * len * 0.55, x[last] - nx[last] * w[last], y[last] - ny[last] * w[last]);
        tail.closePath();
        g.setColor(finFill); g.fill(tail);
        if (kind == Kind.FISH) {
            g.setColor(ray);
            for (int k = -2; k <= 2; k++) { double[] r = rot(tx, ty, sway + open * k / 2.4); g.draw(new Line2D.Double(x[last], y[last], x[last] + r[0] * len * 0.8, y[last] + r[1] * len * 0.8)); }
        }

        // dorsal fin on the back
        int a = kind == Kind.WHALE ? 9 : 3, b = kind == Kind.WHALE ? 11 : 6, m = (a + b) / 2 + 1;
        double high = (kind == Kind.WHALE ? 1.3 : 1.6) * side;
        Path2D dorsal = new Path2D.Double();
        dorsal.moveTo(x[a] + nx[a] * w[a] * 0.8, y[a] + ny[a] * w[a] * 0.8);
        dorsal.quadTo(x[m - 1] + nx[m - 1] * w[m - 1] * high, y[m - 1] + ny[m - 1] * w[m - 1] * high,
                      x[m] + nx[m] * w[m] * high, y[m] + ny[m] * w[m] * high);
        dorsal.quadTo(x[b] + nx[b] * w[b] * 1.1, y[b] + ny[b] * w[b] * 1.1, x[b] + nx[b] * w[b] * 0.8, y[b] + ny[b] * w[b] * 0.8);
        dorsal.closePath();
        g.setColor(finFill); g.fill(dorsal);

        // body outline around the chain, shaded from a dark back to a pale belly
        int cnt = 2 * n + 1; double[] px = new double[cnt], py = new double[cnt];
        double snout = kind == Kind.WHALE ? 0.6 : 0.7;
        px[0] = x[0] + dx[0] * size * snout; py[0] = y[0] + dy[0] * size * snout;
        for (int i = 0; i < n; i++) {
            px[1 + i] = x[i] + nx[i] * w[i]; py[1 + i] = y[i] + ny[i] * w[i];
            px[cnt - 1 - i] = x[i] - nx[i] * w[i]; py[cnt - 1 - i] = y[i] - ny[i] * w[i];
        }
        Path2D hull = Tank.smooth(px, py, cnt);
        int c = n / 3; double sw = Math.max(1, w[c]);
        Color mid = Tank.mix(cBack, cBelly, 0.35), low = Tank.mix(cBack, cBelly, 0.25 + 0.75 * side);
        g.setPaint(new LinearGradientPaint(new Point2D.Double(x[c] + nx[c] * sw, y[c] + ny[c] * sw), new Point2D.Double(x[c] - nx[c] * sw, y[c] - ny[c] * sw),
                new float[] { 0f, 0.5f, 1f }, new Color[] { cBack, mid, low }));
        g.fill(hull);

        // a soft glint along the flank
        Path2D glint = new Path2D.Double(); glint.moveTo(x[1] + nx[1] * w[1] * 0.25, y[1] + ny[1] * w[1] * 0.25);
        for (int i = 2; i < n - 2; i++) glint.lineTo(x[i] + nx[i] * w[i] * 0.25, y[i] + ny[i] * w[i] * 0.25);
        float sheen = (float) ((0.10 + 0.07 * Math.sin(phase * 0.5)) * side * (1 - fade));
        g.setStroke(new BasicStroke((float) (size * 0.22), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(1f, 1f, 1f, Math.max(0f, sheen))); g.draw(glint);
        if (glow) {
            for (int i = 2; i < n - 2; i++) {
                double gx = x[i] - nx[i] * w[i] * 0.2, gy = y[i] - ny[i] * w[i] * 0.2, r = size * 0.5;
                float al = (float) (0.55 + 0.35 * Math.sin(phase * 0.3 + i));
                g.setPaint(new RadialGradientPaint(new Point2D.Double(gx, gy), (float) r, new float[] { 0f, 0.25f, 1f },
                        new Color[] { new Color(0.75f, 1f, 0.95f, al), new Color(0.3f, 0.95f, 0.9f, al * 0.5f), new Color(0.2f, 0.9f, 0.9f, 0f) }));
                g.fill(new Ellipse2D.Double(gx - r, gy - r, 2 * r, 2 * r));
            }
        }

        // pectoral fin
        int p = kind == Kind.WHALE ? 4 : 3;
        double wag = 0.5 + 0.25 * Math.sin(phase * 0.5);
        double[] pd = rot(-dx[p], -dy[p], -up * wag);
        double fl = size * (kind == Kind.WHALE ? 1.2 : 0.8) * side, ox = x[p] - nx[p] * w[p] * 0.5, oy = y[p] - ny[p] * w[p] * 0.5;
        Path2D pec = new Path2D.Double();
        pec.moveTo(ox + dx[p] * size * 0.25, oy + dy[p] * size * 0.25);
        pec.quadTo(ox + pd[0] * fl * 0.6 - nx[p] * fl * 0.5, oy + pd[1] * fl * 0.6 - ny[p] * fl * 0.5, ox + pd[0] * fl, oy + pd[1] * fl);
        pec.quadTo(ox + pd[0] * fl * 0.4, oy + pd[1] * fl * 0.4, ox - dx[p] * size * 0.2, oy - dy[p] * size * 0.2);
        pec.closePath();
        g.setColor(finFill); g.fill(pec);

        // eye: small, dark and calm, with a faint iris and a tiny glint
        int e = kind == Kind.WHALE ? 2 : 1;
        double er = size * (kind == Kind.WHALE ? 0.05 : 0.085);
        double ex = x[e] + nx[e] * w[e] * 0.18 * side + dx[e] * size * 0.3, ey = y[e] + ny[e] * w[e] * 0.18 * side + dy[e] * size * 0.3;
        if (kind == Kind.FISH && size > 16) {
            Color iris = Tank.mix(Tank.mix(cBack, cBelly, 0.5), new Color(0x05080d), 0.35);
            g.setColor(iris); g.fill(new Ellipse2D.Double(ex - er * 1.35, ey - er * 1.35, 2.7 * er, 2.7 * er));
        }
        g.setColor(new Color(0x05080d)); g.fill(new Ellipse2D.Double(ex - er, ey - er, 2 * er, 2 * er));
        if (size > 16) { g.setColor(new Color(1f, 1f, 1f, (float) (0.35 * (1 - fade)))); g.fill(new Ellipse2D.Double(ex - er * 0.55 + nx[e] * er * 0.3, ey - er * 0.55 + ny[e] * er * 0.3, er * 0.5, er * 0.5)); }
    }

    private static double[] rot(double x, double y, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[] { x * c - y * s, x * s + y * c };
    }
}
