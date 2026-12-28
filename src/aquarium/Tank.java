package aquarium;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** The whole scene. World height is always 1000 units; the width follows the window. */
final class Tank {
    static final double H = 1000;
    double W = 1778, t, hour = -1;
    final Random rnd;
    final List<Swimmer> school = new ArrayList<>(), loners = new ArrayList<>();
    final List<double[]> bubbles = new ArrayList<>(), motes = new ArrayList<>(), weeds = new ArrayList<>(), rocks = new ArrayList<>(), vents = new ArrayList<>();
    Swimmer whale; Cassette cassette;
    double nextVisit = 8;

    private static final Color[] SCHOOL = { new Color(0xffb347), new Color(0xff8c42), new Color(0xffd166) };
    private static final Color[][] LONER = {
        { new Color(0xe5446d), new Color(0xa1264a), new Color(0xffc2d1) },
        { new Color(0x3ddc97), new Color(0x1f8a63), new Color(0xd8fff0) },
        { new Color(0x7b6cf6), new Color(0x4a3fb0), new Color(0xdcd8ff) },
        { new Color(0xf7f3e3), new Color(0xd96c3f), new Color(0xffffff) } };

    Tank(long seed) {
        rnd = new Random(seed);
        for (int i = 0; i < 42; i++) {
            Color c = SCHOOL[rnd.nextInt(SCHOOL.length)];
            Swimmer s = new Swimmer(Swimmer.Kind.FISH, 300 + rnd.nextDouble() * 500, 300 + rnd.nextDouble() * 300, rnd.nextBoolean() ? 60 : -60,
                    15 + rnd.nextDouble() * 7, 0.3 + rnd.nextDouble() * 0.3, c, mix(c, new Color(0xc44d1e), 0.55), mix(c, Color.WHITE, 0.6));
            s.minSpeed = 45; s.maxSpeed = 120; school.add(s);
        }
        for (int i = 0; i < 6; i++) {
            Color[] c = LONER[i % LONER.length];
            Swimmer s = new Swimmer(Swimmer.Kind.FISH, rnd.nextDouble() * W, 250 + rnd.nextDouble() * 450, rnd.nextBoolean() ? 30 : -30,
                    30 + rnd.nextDouble() * 22, i < 3 ? 0.05 + rnd.nextDouble() * 0.2 : 0.6 + rnd.nextDouble() * 0.25, c[0], c[1], c[2]);
            s.minSpeed = 18; s.maxSpeed = 48; s.wander = rnd.nextDouble() * 6; loners.add(s);
        }
        for (int i = 0; i < 90; i++) motes.add(new double[] { rnd.nextDouble() * 4000, rnd.nextDouble() * H, 0.8 + rnd.nextDouble() * 2, rnd.nextDouble() * 6, rnd.nextDouble() });
        for (int i = 0; i < 26; i++) weeds.add(new double[] { rnd.nextDouble() * 4000, 120 + rnd.nextDouble() * 260, rnd.nextDouble() * 6, i < 9 ? 0.0 : 0.45 + rnd.nextDouble() * 0.4, rnd.nextInt(3) });
        for (int i = 0; i < 9; i++) rocks.add(new double[] { rnd.nextDouble() * 4000, 160 + rnd.nextDouble() * 260, 90 + rnd.nextDouble() * 200 });
        for (int i = 0; i < 4; i++) vents.add(new double[] { rnd.nextDouble() * 4000, rnd.nextDouble() * 3 });
    }

    static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t), (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t), (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    /** Closed smooth curve through the given points (Catmull-Rom, written as cubic Beziers). */
    static Path2D smooth(double[] px, double[] py, int m) {
        Path2D p = new Path2D.Double(); p.moveTo(px[0], py[0]);
        for (int i = 0; i < m; i++) {
            int a = (i - 1 + m) % m, b = (i + 1) % m, c = (i + 2) % m;
            p.curveTo(px[i] + (px[b] - px[a]) / 6, py[i] + (py[b] - py[a]) / 6, px[b] - (px[c] - px[i]) / 6, py[b] - (py[c] - py[i]) / 6, px[b], py[b]);
        }
        p.closePath(); return p;
    }

    double bed(double x) { return H - 92 + 18 * Math.sin(x * 0.004 + 1) + 9 * Math.sin(x * 0.011); }

    /** 0 at night, 1 at noon. */
    double daylight() {
        double h = hour >= 0 ? hour : java.time.LocalTime.now().toSecondOfDay() / 3600.0;
        return Math.max(0, Math.min(1, (Math.cos((h - 13) * Math.PI / 12) + 0.35) / 1.1));
    }

    void summonWhale() {
        if (whale != null) return;
        boolean right = rnd.nextBoolean();
        whale = new Swimmer(Swimmer.Kind.WHALE, right ? -900 : W + 900, 280 + rnd.nextDouble() * 260, right ? 30 : -30, 135, 0.5,
                new Color(0x2f4b6e), new Color(0x243a57), new Color(0xb9c9d6));
        whale.minSpeed = 26; whale.maxSpeed = 34; whale.maxTurn = 0.15; whale.wander = whale.by;
    }

    void summonCassette() { if (cassette == null) cassette = new Cassette(W * (0.25 + rnd.nextDouble() * 0.5), rnd.nextDouble() * 6); }

    void step(double dt) {
        t += dt;
        if (t >= nextVisit) {
            if (rnd.nextInt(5) < 3) summonWhale(); else summonCassette();
            nextVisit = t + 28 + rnd.nextDouble() * 22;
        }
        for (Swimmer f : school) {
            double sx = 0, sy = 0, ax = 0, ay = 0, cx = 0, cy = 0; int k = 0;
            for (Swimmer o : school) {
                if (o == f) continue;
                double dx = o.bx - f.bx, dy = o.by - f.by, d2 = dx * dx + dy * dy;
                if (d2 > 150 * 150) continue;
                double d = Math.sqrt(d2) + 1e-6;
                if (d < 46) { sx -= dx / d * (46 - d); sy -= dy / d * (46 - d); }
                ax += o.vx; ay += o.vy; cx += o.bx; cy += o.by; k++;
            }
            double fx = sx * 9, fy = sy * 9;
            if (k > 0) { fx += (ax / k - f.vx) * 1.1 + (cx / k - f.bx) * 0.35; fy += (ay / k - f.vy) * 1.1 + (cy / k - f.by) * 0.35; }
            f.wander += rnd.nextGaussian() * dt * 2.5;
            fx += Math.cos(f.wander) * 26; fy += Math.sin(f.wander) * 12;
            double[] b = bounds(f, 170); fx += b[0]; fy += b[1] - f.vy * 1.3;
            if (whale != null) { double[] r = flee(f, whale.bx, whale.by, 330, 4); fx += r[0]; fy += r[1]; }
            if (cassette != null && !cassette.landed) { double[] r = flee(f, cassette.x, cassette.y, 170, 5); fx += r[0]; fy += r[1]; }
            f.step(dt, fx, fy);
        }
        for (Swimmer f : loners) {
            // loners cross the tank, leave the picture and come back later from one of the sides
            f.wander += rnd.nextGaussian() * dt * 0.6;
            double top = 170, bottom = bed(f.bx) - 120 - f.size * 2, fy = Math.sin(f.wander) * 6 - f.vy * 0.8;
            if (f.by < top) fy += (top - f.by) * 0.6; if (f.by > bottom) fy -= (f.by - bottom) * 0.6;
            f.step(dt, f.vx >= 0 ? 6 : -6, fy);
            double out = 80 + f.seg * f.n;
            if (f.bx < -out - 250 || f.bx > W + out + 250) {
                int dir = rnd.nextBoolean() ? 1 : -1;
                f.reset(dir > 0 ? -out - rnd.nextDouble() * 200 : W + out + rnd.nextDouble() * 200, 220 + rnd.nextDouble() * 480, dir, f.minSpeed + rnd.nextDouble() * (f.maxSpeed - f.minSpeed));
            }
        }
        if (whale != null) {
            whale.step(dt, whale.vx > 0 ? 5 : -5, (whale.wander + Math.sin(t * 0.22) * 55 - whale.by) * 0.25 - whale.vy);
            if (whale.bx < -1400 || whale.bx > W + 1400) whale = null;
        }
        if (cassette != null) {
            cassette.step(dt, bed(cassette.x));
            if (!cassette.landed && rnd.nextDouble() < dt * 3) bubbles.add(new double[] { cassette.x + rnd.nextGaussian() * 25, cassette.y, 2 + rnd.nextDouble() * 4, rnd.nextDouble() * 6 });
            if (cassette.done) cassette = null;
        }
        for (double[] v : vents) {
            v[1] -= dt;
            if (v[1] < 0) { v[1] = rnd.nextDouble() < 0.7 ? 0.12 + rnd.nextDouble() * 0.3 : 2 + rnd.nextDouble() * 5;
                double x = v[0] % (W + 200) - 100; bubbles.add(new double[] { x, bed(x), 2 + rnd.nextDouble() * 5, rnd.nextDouble() * 6 }); }
        }
        for (Iterator<double[]> it = bubbles.iterator(); it.hasNext();) {
            double[] b = it.next();
            b[1] -= (38 + b[2] * 11) * dt; b[0] += Math.sin(t * 3 + b[3]) * 14 * dt; b[2] += dt * 0.35;
            if (b[1] < 62) it.remove();
        }
        for (double[] m : motes) { m[0] += (6 + m[4] * 8) * dt; m[1] += Math.sin(t * 0.4 + m[3]) * 5 * dt; if (m[0] > 4000) m[0] -= 4000; }
    }

    private double[] bounds(Swimmer f, double margin) {
        double fx = 0, fy = 0, top = 150, bottom = bed(f.bx) - 110 - f.size * 2;
        if (f.bx < margin) fx += (margin - f.bx) * 1.4; if (f.bx > W - margin) fx -= (f.bx - (W - margin)) * 1.4;
        if (f.by < top) fy += (top - f.by) * 2; if (f.by > bottom) fy -= (f.by - bottom) * 2;
        return new double[] { fx, fy };
    }

    private static double[] flee(Swimmer f, double x, double y, double radius, double force) {
        double dx = f.bx - x, dy = f.by - y, d = Math.hypot(dx, dy) + 1e-6;
        return d > radius ? new double[] { 0, 0 } : new double[] { dx / d * (radius - d) * force, dy / d * (radius - d) * force };
    }

    void paint(Graphics2D g, int pw, int ph) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double s = ph / H; W = pw / s; g.scale(s, s);
        double day = daylight(), cam = Math.sin(t * 0.05) * 40;
        Color top = mix(new Color(0x071c33), new Color(0x3ccfd0), day), deep = mix(new Color(0x01060f), new Color(0x0a3460), day);
        Color water = mix(top, deep, 0.55);
        double dim = (1 - day) * 0.3;
        g.setPaint(new GradientPaint(0, 0, top, 0, (float) H, deep)); g.fill(new Rectangle2D.Double(0, 0, W, H));

        // far rocks
        g.setColor(mix(mix(new Color(0x0b2038), deep, 0.3), water, 0.55));
        for (double[] r : rocks) { double x = wrap(r[0] - cam * 0.15); g.fill(new Ellipse2D.Double(x - r[2], H - 60 - r[1], 2 * r[2], 2 * r[1])); }

        // light shafts from the surface
        for (int i = 0; i < 7; i++) {
            double a = (0.05 + 0.04 * Math.sin(t * 0.31 + i * 2.1)) * (0.25 + 0.75 * day);
            if (a <= 0.005) continue;
            double x0 = (i + 0.5) / 7 * W + Math.sin(t * 0.07 + i * 1.7) * 120, wd = 70 + 40 * Math.sin(t * 0.11 + i), sl = (0.36 + 0.08 * Math.sin(t * 0.05)) * 820;
            Path2D ray = new Path2D.Double(); ray.moveTo(x0, 0); ray.lineTo(x0 + wd, 0); ray.lineTo(x0 + wd + sl + 90, 820); ray.lineTo(x0 + sl - 90, 820); ray.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(1f, 1f, 0.92f, (float) a), 0, 820, new Color(1f, 1f, 0.92f, 0f))); g.fill(ray);
        }
        weeds(g, water, cam, true, dim);

        List<Swimmer> all = new ArrayList<>(school); all.addAll(loners); if (whale != null) all.add(whale);
        all.sort(Comparator.comparingDouble((Swimmer f) -> -f.z));
        boolean drawn = cassette == null;
        for (Swimmer f : all) {
            if (!drawn && f.z < Cassette.Z) { g.translate(-cam * (1 - Cassette.Z), 0); cassette.paint(g, water, dim); g.translate(cam * (1 - Cassette.Z), 0); drawn = true; }
            g.translate(-cam * (1 - f.z), 0); f.paint(g, water, dim); g.translate(cam * (1 - f.z), 0);
        }
        if (!drawn) { g.translate(-cam * (1 - Cassette.Z), 0); cassette.paint(g, water, dim); g.translate(cam * (1 - Cassette.Z), 0); }

        // seabed
        Path2D sand = new Path2D.Double(); sand.moveTo(-50, H);
        for (double x = -50; x <= W + 50; x += 25) sand.lineTo(x, bed(x + cam));
        sand.lineTo(W + 50, H); sand.closePath();
        g.setPaint(new GradientPaint(0, (float) (H - 110), mix(mix(new Color(0x2a3340), new Color(0xd9c594), day), water, 0.35), 0, (float) H, mix(new Color(0x10161f), new Color(0x8f7d55), day)));
        g.fill(sand);
        weeds(g, water, cam, false, dim);

        g.translate(-cam, 0);
        for (double[] b : bubbles) {
            Ellipse2D e = new Ellipse2D.Double(b[0] - b[2], b[1] - b[2], 2 * b[2], 2 * b[2]);
            g.setColor(new Color(1f, 1f, 1f, 0.10f)); g.fill(e);
            g.setStroke(new BasicStroke(1.1f)); g.setColor(new Color(1f, 1f, 1f, 0.55f)); g.draw(e);
            g.fill(new Ellipse2D.Double(b[0] - b[2] * 0.5, b[1] - b[2] * 0.55, b[2] * 0.35, b[2] * 0.35));
        }
        g.translate(cam, 0);
        Color mote = mix(new Color(0x6ff7e0), Color.WHITE, day);
        for (double[] m : motes) {
            double x = wrap(m[0] - cam * (0.4 + m[4] * 0.8));
            g.setColor(new Color(mote.getRed(), mote.getGreen(), mote.getBlue(), (int) (255 * (0.10 + 0.18 * m[4] + (1 - day) * 0.2 * (0.5 + 0.5 * Math.sin(t + m[3]))))));
            g.fill(new Ellipse2D.Double(x, m[1], m[2], m[2]));
        }

        // surface line and vignette
        Path2D surf = new Path2D.Double(); surf.moveTo(0, 0);
        for (double x = 0; x <= W + 20; x += 20) surf.lineTo(x, 34 + 6 * Math.sin(x * 0.012 + t * 0.8) + 3 * Math.sin(x * 0.031 - t * 1.3));
        surf.lineTo(W + 20, 0); surf.closePath();
        g.setColor(new Color(1f, 1f, 1f, (float) (0.05 + 0.13 * day))); g.fill(surf);
        g.setComposite(AlphaComposite.SrcOver);
        g.setPaint(new RadialGradientPaint((float) (W / 2), (float) (H * 0.45), (float) (Math.max(W, H) * 0.75), new float[] { 0.55f, 1f },
                new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 110) }));
        g.fill(new Rectangle2D.Double(0, 0, W, H));
    }

    private double wrap(double x) { double span = W + 400; x %= span; if (x < 0) x += span; return x - 200; }

    private void weeds(Graphics2D g, Color water, double cam, boolean far, double dim) {
        Color[] green = { new Color(0x1f9d6b), new Color(0x2f7d4f), new Color(0x62b36f) };
        for (double[] w : weeds) {
            if ((w[3] > 0.2) != far) continue;
            double z = w[3], sc = 1 - 0.45 * z, x = wrap(w[0] - cam * (1 - z)), y = bed(x + cam) + 6, hgt = w[1] * sc;
            int n = 9; double[] px = new double[2 * n], py = new double[2 * n]; double cx = x, cy = y, ang = -Math.PI / 2;
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1), wd = (10 * sc) * (1 - f * 0.85) + 1;
                double nx = -Math.sin(ang), ny = Math.cos(ang);
                px[i] = cx + nx * wd; py[i] = cy + ny * wd; px[2 * n - 1 - i] = cx - nx * wd; py[2 * n - 1 - i] = cy - ny * wd;
                ang = -Math.PI / 2 + Math.sin(t * 0.8 + w[2] + i * 0.55) * 0.38 * f + Math.sin(t * 0.23 + w[2]) * 0.12;
                cx += Math.cos(ang) * hgt / n; cy += Math.sin(ang) * hgt / n;
            }
            g.setColor(mix(green[(int) w[4]], water, far ? 0.25 + z * 0.6 : 0.08 + dim)); g.fill(smooth(px, py, 2 * n));
        }
    }
}
