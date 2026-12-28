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
final class Swimmer implements Drawable {
    enum Kind { FISH, WHALE }

    final Kind kind;
    final int n;
    final double[] x, y;
    final double size, seg, z;
    final Color body, fin, belly;
    final Species sp;
    final long mark;
    boolean glow;
    double bx, by, vx, vy, minSpeed, maxSpeed, maxTurn = 3, phase, flip = 1, wander;

    Swimmer(Species sp, double bx, double by, double vx, double size, double z, long mark) {
        this(Kind.FISH, sp, bx, by, vx, size, z, sp.back(), sp.fin(), sp.belly(), mark);
    }

    Swimmer(Kind kind, double bx, double by, double vx, double size, double z, Color body, Color fin, Color belly) {
        this(kind, null, bx, by, vx, size, z, body, fin, belly, 0);
    }

    private Swimmer(Kind kind, Species sp, double bx, double by, double vx, double size, double z, Color body, Color fin, Color belly, long mark) {
        this.kind = kind; this.sp = sp; this.mark = mark;
        this.n = kind == Kind.WHALE ? 16 : 12;
        this.size = size * (1 - 0.45 * z);
        this.seg = this.size * (kind == Kind.WHALE ? 7.5 : sp.len()) / (n - 1);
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
        double off = Math.sin(phase) * size * (kind == Kind.WHALE ? 0.10 : 0.03);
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

    @Override public double z() { return z; }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        if (kind == Kind.FISH) paintFish(g, water, dim); else paintWhale(g, water, dim);
    }

    private void paintWhale(Graphics2D g, Color water, double dim) {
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
        if (kind != Kind.WHALE) { g.setColor(new Color(1f, 1f, 1f, Math.max(0f, sheen))); g.draw(glint); }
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
        double fl = size * (kind == Kind.WHALE ? 2.1 : 0.8) * side, ox = x[p] - nx[p] * w[p] * 0.5, oy = y[p] - ny[p] * w[p] * 0.5;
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

    // ---- fish, seen from the side ---------------------------------------------------------

    private double[] fx, fy, fdx, fdy, fnx, fny;
    private double fside;

    /** Point on the body: t runs from snout (0) to tail root (1), v from belly edge (-1) to back edge (1), extra is added along the back direction. */
    private double[] pt(double t, double v, double extra) {
        double tc = Math.max(0, Math.min(1, t)), u = tc * (n - 1);
        int i = Math.min(n - 2, (int) u); double f = u - i;
        double px = fx[i] + (fx[i + 1] - fx[i]) * f, py = fy[i] + (fy[i + 1] - fy[i]) * f;
        double ax = fdx[i] + (fdx[i + 1] - fdx[i]) * f, ay = fdy[i] + (fdy[i + 1] - fdy[i]) * f;
        double qx = fnx[i] + (fnx[i + 1] - fnx[i]) * f, qy = fny[i] + (fny[i + 1] - fny[i]) * f;
        double len = seg * (n - 1), over = t - tc;                       // beyond the ends: straight on
        double w = size * Species.at(v >= 0 ? sp.backLine() : sp.bellyLine(), tc);
        double o = v * w + extra;
        return new double[] { px - ax * over * len + qx * o, py - ay * over * len + qy * o };
    }

    private void edgeFin(Graphics2D g, double ta, double tb, int sgn, double h, double peak, double sweep, int rays, Color fill, Color ray) {
        if (h <= 0 || fside < 0.15) return;
        double[][] base = new double[rays + 1][], tip = new double[rays + 1][];
        double len = seg * (n - 1);
        for (int k = 0; k <= rays; k++) {
            double u = k / (double) rays, t = ta + (tb - ta) * u;
            double shape = u < peak ? 0.45 + 0.55 * u / peak : 1 - 0.8 * (u - peak) / (1 - peak);
            double hh = h * size * shape * fside, lean = (sweep + 0.12 * Math.sin(phase * 0.6 - t * 5)) * hh / len;
            base[k] = pt(t, sgn * 0.9, 0); tip[k] = pt(t + lean, sgn, sgn * hh);
        }
        Path2D f = new Path2D.Double(); f.moveTo(base[0][0], base[0][1]);
        for (int k = 1; k <= rays; k++) f.lineTo(base[k][0], base[k][1]);
        for (int k = rays; k >= 0; k--) f.lineTo(tip[k][0], tip[k][1]);
        f.closePath(); g.setColor(fill); g.fill(f);
        if (ray.getAlpha() == 0) return;
        Path2D lines = new Path2D.Double();
        for (int k = 0; k <= rays; k++) { lines.moveTo(base[k][0], base[k][1]); lines.lineTo(tip[k][0], tip[k][1]); }
        g.setColor(ray); g.draw(lines);
    }

    private void pairedFin(Graphics2D g, double t, double v, double length, double angle, Color fill, Color ray) {
        if (length <= 0 || fside < 0.15) return;
        double[] o = pt(t, v, 0), a = pt(t + 0.05, v, 0), q = pt(t, v, -1);
        double bx0 = a[0] - o[0], by0 = a[1] - o[1], bl = Math.hypot(bx0, by0); bx0 /= bl; by0 /= bl;       // towards the tail
        double ux = q[0] - o[0], uy = q[1] - o[1], ul = Math.hypot(ux, uy); ux /= ul; uy /= ul;             // towards the belly
        double c = Math.cos(angle), s = Math.sin(angle), L = length * size * fside;
        double dx = bx0 * c + ux * s, dy = by0 * c + uy * s, px = -dy, py = dx;
        Path2D f = new Path2D.Double(); f.moveTo(o[0], o[1]);
        f.quadTo(o[0] + dx * L * 0.5 + px * L * 0.3, o[1] + dy * L * 0.5 + py * L * 0.3, o[0] + dx * L, o[1] + dy * L);
        f.quadTo(o[0] + dx * L * 0.55 - px * L * 0.22, o[1] + dy * L * 0.55 - py * L * 0.22, o[0], o[1]);
        f.closePath(); g.setColor(fill); g.fill(f);
        if (ray.getAlpha() == 0) return;
        Path2D lines = new Path2D.Double();
        for (int k = -1; k <= 1; k++) { lines.moveTo(o[0], o[1]); lines.lineTo(o[0] + dx * L * 0.85 + px * L * 0.1 * k, o[1] + dy * L * 0.85 + py * L * 0.1 * k); }
        g.setColor(ray); g.draw(lines);
    }

    private void paintFish(Graphics2D g, Color water, double dim) {
        double fade = Math.min(0.92, z * 0.7 + dim), up = flip >= 0 ? 1 : -1;
        fside = Math.abs(flip);
        boolean fine = size > 14;
        Color cBack = Tank.mix(body, water, fade), cFin = Tank.mix(fin, water, fade), cBelly = Tank.mix(belly, water, fade), dark = Tank.mix(new Color(0x05080d), water, fade * 0.5);
        if (fdx == null) { fdx = new double[n]; fdy = new double[n]; fnx = new double[n]; fny = new double[n]; }
        fx = x; fy = y;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            double ex = x[a] - x[b], ey = y[a] - y[b], d = Math.hypot(ex, ey);
            fdx[i] = ex / d; fdy[i] = ey / d; fnx[i] = fdy[i] * up; fny[i] = -fdx[i] * up;
        }
        boolean shark = sp.pattern() == Species.SHARK;
        Color finFill = new Color(cFin.getRed(), cFin.getGreen(), cFin.getBlue(), shark ? 255 : 165), ray = new Color(cBelly.getRed(), cBelly.getGreen(), cBelly.getBlue(), fine && !shark ? 60 : 0);
        g.setStroke(new BasicStroke((float) Math.max(0.4, size * 0.028)));

        // tail fin: forked, its beat towards the viewer shows as a change of length
        double beat = 0.62 + 0.38 * Math.abs(Math.cos(phase)), tl = sp.tailLen() * size * beat, spread = sp.tailSpread() * size;
        double[] root = pt(1, 0, 0), ru = pt(1, 0.9, 0), rl = pt(1, -0.9, 0), tu = pt(1 + tl * sp.upper() / (seg * (n - 1)), 0, spread * sp.upper()), tlo = pt(1 + tl / (seg * (n - 1)), 0, -spread),
                 notch = pt(1 + tl * (1 - sp.fork()) / (seg * (n - 1)), 0, 0);
        Path2D tail = new Path2D.Double(); tail.moveTo(ru[0], ru[1]);
        tail.quadTo((ru[0] + tu[0]) / 2 + (tu[0] - root[0]) * 0.02, (ru[1] + tu[1]) / 2 + (tu[1] - notch[1]) * 0.12, tu[0], tu[1]);
        tail.quadTo((tu[0] + notch[0]) / 2, (tu[1] + notch[1]) / 2 + (notch[1] - tu[1]) * 0.25, notch[0], notch[1]);
        tail.quadTo((tlo[0] + notch[0]) / 2, (tlo[1] + notch[1]) / 2 + (notch[1] - tlo[1]) * 0.25, tlo[0], tlo[1]);
        tail.quadTo((rl[0] + tlo[0]) / 2 + (tlo[0] - root[0]) * 0.02, (rl[1] + tlo[1]) / 2 + (tlo[1] - notch[1]) * 0.12, rl[0], rl[1]);
        tail.closePath(); g.setColor(finFill); g.fill(tail);
        if (ray.getAlpha() > 0) {
            Path2D lines = new Path2D.Double();
            for (int k = 0; k <= 8; k++) {
                double u = k / 8.0, ex = u < 0.5 ? tu[0] + (notch[0] - tu[0]) * u * 2 : notch[0] + (tlo[0] - notch[0]) * (u - 0.5) * 2, ey = u < 0.5 ? tu[1] + (notch[1] - tu[1]) * u * 2 : notch[1] + (tlo[1] - notch[1]) * (u - 0.5) * 2;
                lines.moveTo(root[0], root[1]); lines.lineTo(root[0] + (ex - root[0]) * 0.92, root[1] + (ey - root[1]) * 0.92);
            }
            g.setColor(ray); g.draw(lines);
        }

        // fins along the back and the belly
        edgeFin(g, sp.d1a(), sp.d1b(), 1, sp.d1h(), shark ? 0.55 : 0.3, shark ? 1.1 : 0.5, fine ? 8 : 3, finFill, ray);
        edgeFin(g, sp.d2a(), sp.d2b(), 1, sp.d2h(), 0.25, 0.9, fine ? 6 : 3, finFill, ray);
        edgeFin(g, sp.ana(), sp.anb(), -1, sp.anh(), 0.25, 0.9, fine ? 6 : 3, finFill, ray);
        if (fine) pairedFin(g, sp.pelT(), -0.85, sp.pelL(), 1.0 + 0.1 * Math.sin(phase * 0.4), finFill, ray);

        // body: snout, back line, tail root, belly line
        int cnt = 2 * n + 1; double[] px = new double[cnt], py = new double[cnt];
        double[] q = pt(-0.035, -0.2, 0); px[0] = q[0]; py[0] = q[1];
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            q = pt(t, 1, 0); px[1 + i] = q[0]; py[1 + i] = q[1];
            q = pt(t, -1, 0); px[cnt - 1 - i] = q[0]; py[cnt - 1 - i] = q[1];
        }
        Path2D hull = Tank.smooth(px, py, cnt);
        if (fine) {
            double[] g0 = pt(0.35, 1, 0), g1 = pt(0.35, -1, 0);
            Color low = Tank.mix(cBack, cBelly, 0.25 + 0.75 * fside);
            g.setPaint(new LinearGradientPaint(new Point2D.Double(g0[0], g0[1]), new Point2D.Double(g1[0] + 0.01, g1[1] + 0.01),
                    new float[] { 0f, 0.42f, 0.8f, 1f }, new Color[] { cBack, Tank.mix(cBack, cBelly, 0.3), low, Tank.mix(low, cBack, 0.12) }));
            g.fill(hull);
        } else {
            // small fish: two plain tones instead of a shaded flank
            g.setColor(Tank.mix(cBack, cBelly, 0.22)); g.fill(hull);
            int k = n - 2; double[] bx2 = new double[2 * k], by2 = new double[2 * k];
            for (int i = 0; i < k; i++) {
                double t = (i + 1) / (double) (n - 1);
                q = pt(t, -0.96, 0); bx2[i] = q[0]; by2[i] = q[1];
                q = pt(t, 0.05 * fside - 0.9 * (1 - fside), 0); bx2[2 * k - 1 - i] = q[0]; by2[2 * k - 1 - i] = q[1];
            }
            Path2D under = new Path2D.Double(); under.moveTo(bx2[0], by2[0]);
            for (int i = 1; i < 2 * k; i++) under.lineTo(bx2[i], by2[i]);
            under.closePath(); g.setColor(Tank.mix(cBack, cBelly, 0.25 + 0.75 * fside)); g.fill(under);
        }

        if (fine && fside > 0.5) {
            Color mk = new Color(dark.getRed(), dark.getGreen(), dark.getBlue(), 60);
            g.setColor(mk);
            if (sp.pattern() == Species.BARS) {
                Path2D bar = new Path2D.Double();
                for (int k = 0; k < 6; k++) {
                    double t = 0.3 + k * 0.105, wd = 0.022 - k * 0.002;
                    double[] a = pt(t - wd, 0.97, 0), b = pt(t + wd, 0.97, 0), c = pt(t + wd * 0.4 + 0.01, -0.25, 0), d = pt(t - wd * 0.4 + 0.01, -0.25, 0);
                    bar.moveTo(a[0], a[1]); bar.lineTo(b[0], b[1]); bar.lineTo(c[0], c[1]); bar.lineTo(d[0], d[1]); bar.closePath();
                }
                g.fill(bar);
            } else if (sp.pattern() == Species.SPOTS) {
                java.util.Random r = new java.util.Random(mark); Path2D dots = new Path2D.Double();
                for (int k = 0; k < 26; k++) {
                    double[] c = pt(0.24 + r.nextDouble() * 0.66, -0.5 + r.nextDouble() * 1.35, 0); double rr = size * (0.04 + r.nextDouble() * 0.05);
                    dots.append(new Ellipse2D.Double(c[0] - rr, c[1] - rr, 2 * rr, 2 * rr), false);
                }
                g.fill(dots);
            } else if (sp.pattern() == Species.STRIPE) {
                Path2D st = new Path2D.Double(); double[] c = pt(0.24, 0.3, 0); st.moveTo(c[0], c[1]);
                for (int k = 1; k <= 10; k++) { c = pt(0.24 + k * 0.074, 0.3 - k * 0.025, 0); st.lineTo(c[0], c[1]); }
                g.setStroke(new BasicStroke((float) (size * 0.1), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(st);
            }
            // lateral line and a faint glint high on the flank
            g.setStroke(new BasicStroke((float) Math.max(0.5, size * 0.022), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D ll = new Path2D.Double(); double[] c = pt(0.24, 0.32, 0); ll.moveTo(c[0], c[1]);
            for (int k = 1; k <= 12; k++) { double t = 0.24 + k * 0.063; c = pt(t, 0.32 - 0.3 * Math.sin((t - 0.24) * 2.1), 0); ll.lineTo(c[0], c[1]); }
            g.setColor(new Color(dark.getRed(), dark.getGreen(), dark.getBlue(), 70)); g.draw(ll);
            Path2D gl = new Path2D.Double(); c = pt(0.3, 0.55, 0); gl.moveTo(c[0], c[1]);
            for (int k = 1; k <= 8; k++) { c = pt(0.3 + k * 0.06, 0.55, 0); gl.lineTo(c[0], c[1]); }
            g.setStroke(new BasicStroke((float) (size * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(1f, 1f, 1f, (float) Math.max(0, (0.05 + 0.04 * Math.sin(phase * 0.5)) * (1 - fade)))); g.draw(gl);

            // gill cover and mouth
            g.setStroke(new BasicStroke((float) Math.max(0.6, size * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(dark.getRed(), dark.getGreen(), dark.getBlue(), 85));
            if (sp.pattern() == Species.SHARK) {
                Path2D slits = new Path2D.Double();
                for (int k = 0; k < 5; k++) { double[] s0 = pt(sp.head() - 0.045 + k * 0.022, 0.1, 0), s1 = pt(sp.head() - 0.04 + k * 0.022, -0.5, 0); slits.moveTo(s0[0], s0[1]); slits.lineTo(s1[0], s1[1]); }
                g.draw(slits);
                double[] m0 = pt(0.035, -0.82, 0), m1 = pt(sp.head() * 0.55, -0.6, 0);
                g.draw(new Line2D.Double(m0[0], m0[1], m1[0], m1[1]));
            } else {
                double[] o0 = pt(sp.head() - 0.03, 0.72, 0), o1 = pt(sp.head() + 0.05, -0.05, 0), o2 = pt(sp.head() - 0.02, -0.8, 0);
                Path2D gill = new Path2D.Double(); gill.moveTo(o0[0], o0[1]); gill.quadTo(o1[0], o1[1], o2[0], o2[1]);
                g.draw(gill);
                double[] m0 = pt(-0.03, -0.22, 0), m1 = pt(sp.head() * 0.3, -0.42, 0);
                g.draw(new Line2D.Double(m0[0], m0[1], m1[0], m1[1]));
            }
            g.setStroke(new BasicStroke((float) Math.max(0.4, size * 0.028)));
            pairedFin(g, sp.head() + 0.03, -0.25, sp.pecL(), 0.55 + 0.25 * Math.sin(phase * 0.7), new Color(cFin.getRed(), cFin.getGreen(), cFin.getBlue(), 120), ray);
        }
        if (glow) {
            for (int k = 0; k < 7; k++) {
                double[] c = pt(0.26 + k * 0.095, -0.55, 0); double r = size * 0.34;
                float al = (float) (0.5 + 0.35 * Math.sin(phase * 0.3 + k));
                g.setPaint(new RadialGradientPaint(new Point2D.Double(c[0], c[1]), (float) r, new float[] { 0f, 0.22f, 1f },
                        new Color[] { new Color(0.75f, 1f, 0.95f, al), new Color(0.3f, 0.95f, 0.9f, al * 0.45f), new Color(0.2f, 0.9f, 0.9f, 0f) }));
                g.fill(new Ellipse2D.Double(c[0] - r, c[1] - r, 2 * r, 2 * r));
            }
        }

        // eye: a metallic iris with a large dark pupil, no white
        double[] e = pt(sp.head() * 0.42, 0.34 * fside, 0); double er = size * sp.eye();
        if (fine && sp.pattern() != Species.SHARK) {
            Color iris = Tank.mix(Tank.mix(new Color(0xb9a36a), belly, 0.45), water, Math.min(0.95, fade + 0.15));
            g.setColor(dark); g.fill(new Ellipse2D.Double(e[0] - er * 1.12, e[1] - er * 1.12, 2.24 * er, 2.24 * er));
            g.setColor(iris); g.fill(new Ellipse2D.Double(e[0] - er, e[1] - er, 2 * er, 2 * er));
            g.setColor(new Color(0x05080d)); g.fill(new Ellipse2D.Double(e[0] - er * 0.62, e[1] - er * 0.62, 1.24 * er, 1.24 * er));
            g.setColor(new Color(1f, 1f, 1f, (float) (0.4 * (1 - fade)))); g.fill(new Ellipse2D.Double(e[0] - er * 0.45, e[1] - er * 0.5, er * 0.3, er * 0.3));
        } else {
            g.setColor(new Color(0x05080d)); g.fill(new Ellipse2D.Double(e[0] - er * 0.8, e[1] - er * 0.8, 1.6 * er, 1.6 * er));
        }
    }

    private static double[] rot(double x, double y, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[] { x * c - y * s, x * s + y * c };
    }
}
