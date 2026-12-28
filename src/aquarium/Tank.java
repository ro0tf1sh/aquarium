package aquarium;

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
    /** True while the graphics card draws: then nothing needs to be prepared as a picture. */
    static boolean direct;
    /** Guests and how often they come, relative to each other. */
    static final String[] GUESTS = { "whale", "shark", "turtle", "record", "floppies", "cassette", "television", "tapehead", "bottle" };
    /** How hard the glass steers a hunted fish back. */
    private static final double GLASS = 2600;
    private static final int[] WEIGHT = { 6, 4, 6, 3, 3, 4, 2, 3, 4 };
    private static final Color[] JELLY = { new Color(0x6fe9ff), new Color(0xb79bff), new Color(0xff9ecb) };

    double W = 1778, t, hour = -1, pace = 1;
    /** A whole day passes in this many seconds; 0: the tank keeps the time of the clock (or of hour, if that is set). */
    double dayLength;
    private final double startHour = java.time.LocalTime.now().toSecondOfDay() / 3600.0;
    /** How loud the music is, 0 to 1, and the beat that just fell, 1 fading to 0. Both stay 0 while nobody listens. */
    double music, beat;
    private double heard; private int bursts;
    private Ear ear;
    final Random rnd;
    final List<Swimmer> school = new ArrayList<>(), loners = new ArrayList<>(), prey = new ArrayList<>();
    /** Cat cinema: two or three bright fish join the others, dart about and flee from whatever touches the glass. */
    boolean cats;
    private double pawX, pawY, pawT = -99;
    final List<Jelly> jellies = new ArrayList<>();
    final List<Visitor> visitors = new ArrayList<>();
    final Crab crab = new Crab();
    private final List<double[]> bubbles = new ArrayList<>(), motes = new ArrayList<>(), weeds = new ArrayList<>(), rocks = new ArrayList<>(), vents = new ArrayList<>();
    private double nextVisit = 8;
    private java.awt.image.BufferedImage backdrop, sandStrip;
    private int backKey = -1;

    Tank(long seed) {
        rnd = new Random(seed);
        for (int i = 0; i < 28; i++) {
            Swimmer s = new Swimmer(Species.HERRING, 300 + rnd.nextDouble() * 500, 300 + rnd.nextDouble() * 300, rnd.nextBoolean() ? 60 : -60,
                    17 + rnd.nextDouble() * 7, 0.3 + rnd.nextDouble() * 0.3, rnd.nextLong());
            s.minSpeed = 32; s.maxSpeed = 85; school.add(s);
        }
        for (int i = 0; i < Species.LONERS.length; i++) {
            Species sp = Species.LONERS[i];
            Swimmer s = new Swimmer(sp, rnd.nextDouble() * W, 250 + rnd.nextDouble() * 450, rnd.nextBoolean() ? 30 : -30,
                    34 + rnd.nextDouble() * 22, i < 3 ? 0.05 + rnd.nextDouble() * 0.2 : 0.55 + rnd.nextDouble() * 0.25, rnd.nextLong());
            s.minSpeed = 14; s.maxSpeed = 32; s.glow = sp == Species.LANTERN; s.wander = rnd.nextDouble() * 6; loners.add(s);
        }
        for (int i = 0; i < 4; i++) jellies.add(newJelly(true));
        for (int i = 0; i < 90; i++) motes.add(new double[] { rnd.nextDouble() * 4000, rnd.nextDouble() * H, 0.8 + rnd.nextDouble() * 2, rnd.nextDouble() * 6, rnd.nextDouble() });
        for (int i = 0; i < 26; i++) weeds.add(new double[] { rnd.nextDouble() * 4000, 120 + rnd.nextDouble() * 260, rnd.nextDouble() * 6, i < 9 ? 0.0 : 0.45 + rnd.nextDouble() * 0.4, rnd.nextInt(3) });
        for (int i = 0; i < 9; i++) rocks.add(new double[] { rnd.nextDouble() * 4000, 160 + rnd.nextDouble() * 260, 90 + rnd.nextDouble() * 200 });
        for (int i = 0; i < 4; i++) vents.add(new double[] { rnd.nextDouble() * 4000, rnd.nextDouble() * 3 });
        crab.x = 200 + rnd.nextDouble() * 900; crab.speed = 20;
    }

    private Jelly newJelly(boolean anywhere) {
        boolean right = rnd.nextBoolean();
        double x = anywhere ? rnd.nextDouble() * W : (right ? -150 : W + 150);
        return new Jelly(x, 200 + rnd.nextDouble() * 450, (right ? 1 : -1) * (5 + rnd.nextDouble() * 6), 28 + rnd.nextDouble() * 30, rnd.nextDouble() * 0.7, rnd.nextDouble() * 6, JELLY[rnd.nextInt(JELLY.length)]);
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

    int bubbleCount() { return bubbles.size(); }

    void bubble(double x, double y, double r) { bubbles.add(new double[] { x, y, r, rnd.nextDouble() * 6 }); }

    /** The time of day in the tank, 0 to 24. */
    double hourNow() {
        if (dayLength > 0) return ((hour >= 0 ? hour : startHour) + t * 24 / dayLength) % 24;
        return hour >= 0 ? hour % 24 : java.time.LocalTime.now().toSecondOfDay() / 3600.0;
    }

    /** 1 while the sun stands low, at dawn and at dusk; 0 by day and at night. */
    double twilight() { return Math.max(0, 1 - Math.abs(daylight() - 0.3) / 0.3); }

    /** Lets the tank listen to what the computer plays, or stops that. */
    void listen(boolean on) {
        if (on) { if (ear == null) ear = new Ear(); ear.start(); hear(0, 1); }
        else if (ear != null) { ear.stop(); heard = 0; }
    }

    boolean listening() { return ear != null && ear.listening(); }

    /** Tells the tank what was heard: how loud it is (0 to 1) and how many beats fell since the last time. */
    void hear(double level, int beats) {
        heard = Math.max(0, Math.min(1, level));
        if (beats > 0) { beat = 1; bursts = Math.min(3, bursts + beats); }
    }

    /** 0 at night, 1 at noon. */
    double daylight() {
        double h = hourNow();
        return Math.max(0, Math.min(1, (Math.cos((h - 13) * Math.PI / 12) + 0.35) / 1.1));
    }

    /** Calls a guest by name. Returns false if the name is unknown. */
    boolean summon(String name) {
        boolean right = rnd.nextBoolean();
        double sx = W * (0.25 + rnd.nextDouble() * 0.5), wob = rnd.nextDouble() * 6;
        Visitor v;
        switch (name) {
            case "whale" -> {
                Swimmer s = new Swimmer(Swimmer.Kind.WHALE, right ? -900 : W + 900, 280 + rnd.nextDouble() * 260, right ? 30 : -30, 135, 0.5,
                        new Color(0x16263a), new Color(0x1a2c42), new Color(0x66788a));
                s.minSpeed = 26; s.maxSpeed = 34; s.maxTurn = 0.15; v = new Passage(s, 330, 4);
            }
            case "shark" -> {
                Swimmer s = new Swimmer(Species.REQUIEM, right ? -600 : W + 600, 260 + rnd.nextDouble() * 300, right ? 60 : -60, 125, 0.25, rnd.nextLong());
                s.minSpeed = 55; s.maxSpeed = 70; s.maxTurn = 0.2; v = new Passage(s, 430, 7);
            }
            case "turtle" -> v = new Turtle(this);
            case "record" -> v = new VinylRay(this);
            case "floppies" -> v = new FloppyShoal(this);
            case "cassette" -> v = new Cassette(sx, wob);
            case "television" -> v = new Television(sx, wob, rnd.nextLong());
            case "tapehead" -> v = new TapeHead(sx, wob);
            case "bottle" -> v = new Bottle(this);
            default -> { return false; }
        }
        visitors.add(v); return true;
    }

    private void schedule() {
        if (t < nextVisit) return;
        // at night the tank is left alone more
        nextVisit = t + (24 + rnd.nextDouble() * 22) * pace * (1 + 1.2 * (1 - daylight()));
        if (visitors.size() >= 2) return;
        int sum = 0; for (int w : WEIGHT) sum += w;
        int pick = rnd.nextInt(sum), i = 0;
        while (pick >= WEIGHT[i]) pick -= WEIGHT[i++];
        summon(GUESTS[i]);
    }

    /** Something touched the glass at this point of the picture (given in the units of a picture pw by ph large). */
    void pawAt(double px, double py, double pw, double ph) {
        if (pw <= 0 || ph <= 0) return;
        pawX = px * H / ph + Math.sin(t * 0.05) * 40; pawY = py * H / ph; pawT = t;
    }

    void step(double dt) {
        t += dt;
        if (listening()) hear(ear.level(), ear.takeBeats());
        music += (heard - music) * (1 - Math.exp(-dt / 0.4)); beat *= Math.exp(-dt / 0.22);
        if (music < 1e-4) music = 0; if (beat < 1e-4) beat = 0;
        // every beat sends a few bubbles up from one of the vents
        for (; bursts > 0; bursts--) {
            double[] v = vents.get(rnd.nextInt(vents.size())); double x = v[0] % (W + 200) - 100;
            for (int k = 0, n = 2 + rnd.nextInt(2); k < n && bubbles.size() < 160; k++) bubble(x + rnd.nextDouble() * 18 - 9, bed(x) - k * 16, 2 + rnd.nextDouble() * 4);
        }
        // the shoal by the time of day: slow and low at night, a little livelier with music
        double day = daylight(), calm = (0.68 + 0.32 * day) * (1 + 0.25 * music);
        schedule();
        if (cats && prey.isEmpty()) {
            for (int i = 0; i < 3; i++) {
                Swimmer s = new Swimmer(Species.PREY, W * (0.15 + 0.7 * rnd.nextDouble()), 220 + rnd.nextDouble() * 460, rnd.nextBoolean() ? 80 : -80, 30, rnd.nextDouble() * 0.12, rnd.nextLong());
                s.minSpeed = 45; s.maxSpeed = 330; s.wander = rnd.nextDouble() * 6; prey.add(s);
            }
        }
        List<double[]> scares = new ArrayList<>();
        if (cats && t - pawT < 1.0) scares.add(new double[] { pawX, pawY, 330, 16 });
        // the shoal as always; in the cat cinema a few bright fish join it, which dart about on their own
        for (int pass = 0; pass < (cats ? 2 : 1); pass++) {
            boolean hunt = pass == 1;
            List<Swimmer> flock = hunt ? prey : school;
            double near = hunt ? 300 : 150, apart = hunt ? 150 : 46, together = hunt ? 0.08 : 0.35;
            for (Iterator<Visitor> it = visitors.iterator(); it.hasNext();) {
                Visitor v = it.next(); v.step(dt, this);
                if (v.done()) it.remove(); else if (v.scare() != null) scares.add(v.scare());
            }
            for (Swimmer f : flock) {
                double sx = 0, sy = 0, ax = 0, ay = 0, cx = 0, cy = 0; int k = 0;
                for (Swimmer o : flock) {
                    if (o == f) continue;
                    double dx = o.bx - f.bx, dy = o.by - f.by, d2 = dx * dx + dy * dy;
                    if (d2 > near * near) continue;
                    double d = Math.sqrt(d2) + 1e-6;
                    if (d < apart) { sx -= dx / d * (apart - d); sy -= dy / d * (apart - d); }
                    ax += o.vx; ay += o.vy; cx += o.bx; cy += o.by; k++;
                }
                double fx = sx * 9, fy = sy * 9;
                if (k > 0) { fx += (ax / k - f.vx) * 1.1 + (cx / k - f.bx) * together; fy += (ay / k - f.vy) * 1.1 + (cy / k - f.by) * together; }
                f.wander += rnd.nextGaussian() * dt * 2.5;
                double lively = hunt ? 1 : 1 + 0.8 * music;
                fx += Math.cos(f.wander) * 26 * lively; fy += Math.sin(f.wander) * 12 * lively;
                if (!hunt) { f.minSpeed = 32 * calm; f.maxSpeed = 85 * calm; }
                if (hunt) {
                    // now and then a fish shoots off in a new direction and coasts again: the kind of movement a cat cannot ignore
                    if (f.dart > 0) { f.dart -= dt; fx += Math.cos(f.wander) * 420; fy += Math.sin(f.wander) * 200; }
                    else if (rnd.nextDouble() < dt * 0.28) {
                        // near the glass the dash goes back towards the middle
                        boolean edge = f.bx < 360 || f.bx > W - 360 || f.by < 230 || f.by > 720;
                        f.dart = 0.35 + rnd.nextDouble() * 0.3;
                        f.wander = edge ? Math.atan2(480 - f.by, W / 2 - f.bx) + rnd.nextGaussian() * 0.7 : rnd.nextDouble() * Math.PI * 2;
                    }
                    else { fx -= f.vx * 0.9; }
                }
                double margin = hunt ? 280 : 170, top = 150, bottom = bed(f.bx) - 110 - f.size * 2, wall = hunt ? 9 : 1.4, lid = hunt ? 9 : 2;
                if (f.bx < margin) fx += (margin - f.bx) * wall; if (f.bx > W - margin) fx -= (f.bx - (W - margin)) * wall;
                if (f.by < top) fy += (top - f.by) * lid; if (f.by > bottom) fy -= (f.by - bottom) * lid;
                fy -= f.vy * 1.3;
                // at night the shoal rests lower in the water and rises and dives less
                if (!hunt) fy += (1 - day) * (0.035 * (bottom - 190 - f.by) - f.vy * 1.4);
                for (double[] s : scares) {
                    double dx = f.bx - s[0], dy = f.by - s[1], d = Math.hypot(dx, dy) + 1e-6;
                    if (d < s[2]) { fx += dx / d * (s[2] - d) * s[3]; fy += dy / d * (s[2] - d) * s[3]; }
                }
                if (hunt) {
                    // the glass itself: a fish heading out of the picture is steered back, however hard it was chased.
                    // It turns as a fish turns, in a curve; thrown back on the spot it looked like folded paper.
                    if (f.bx < 150 && f.vx < 0) fx = Math.max(fx, 0) + GLASS; if (f.bx > W - 150 && f.vx > 0) fx = Math.min(fx, 0) - GLASS;
                    if (f.by < 170 && f.vy < 0) fy = Math.max(fy, 0) + GLASS; if (f.by > bottom && f.vy > 0) fy = Math.min(fy, 0) - GLASS;
                }
                f.step(dt, fx, fy);
                if (hunt) {
                    // and it never gets through the glass: for the moment of the turn it glides along it
                    f.bx = Math.max(40, Math.min(W - 40, f.bx)); f.by = Math.max(90, Math.min(bottom + 70, f.by));
                }
            }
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
        for (int i = 0; i < jellies.size(); i++) {
            Jelly j = jellies.get(i); j.step(dt * (1 + 1.6 * beat * music)); j.glow = 1 + 0.9 * (1 - day) + 0.5 * beat * music;
            if (j.y < 120) j.phase = Math.PI + 0.01;                       // rest and sink when close to the surface
            if (j.x < -260 || j.x > W + 260 || j.y > H) jellies.set(i, newJelly(false));
        }
        crab.step(dt, this);
        for (double[] v : vents) {
            v[1] -= dt;
            if (v[1] < 0) { v[1] = rnd.nextDouble() < 0.6 ? 0.2 + rnd.nextDouble() * 0.4 : 5 + rnd.nextDouble() * 10;
                double x = v[0] % (W + 200) - 100; bubble(x, bed(x), 2 + rnd.nextDouble() * 5); }
        }
        for (Iterator<double[]> it = bubbles.iterator(); it.hasNext();) {
            double[] b = it.next();
            b[1] -= (38 + b[2] * 11) * dt; b[0] += Math.sin(t * 3 + b[3]) * 14 * dt; b[2] += dt * 0.35;
            if (b[1] < 62) it.remove();
        }
        for (double[] m : motes) { m[0] += (6 + m[4] * 8) * dt; m[1] += Math.sin(t * 0.4 + m[3]) * 5 * dt; if (m[0] > 4000) m[0] -= 4000; }
    }

    void paint(Graphics2D g, int pw, int ph) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        java.awt.geom.AffineTransform at0 = g.getTransform();
        double s = ph / H; W = pw / s; g.scale(s, s);
        double day = daylight(), cam = Math.sin(t * 0.05) * 40;
        double low = twilight();
        // while the sun stands low the water near the surface turns warm:
        // it is a glow that lies on the upper third and thins out downwards; the water below keeps its blue
        Color top = mix(new Color(0x04101f), new Color(0x10506a), day), glow = new Color(0xe8, 0x86, 0x4a, (int) Math.round(150 * low)), noGlow = new Color(0xe8, 0x86, 0x4a, 0), deep = mix(new Color(0x00030a), new Color(0x031628), day);
        Color water = mix(top, deep, 0.55);
        double dim = 0.08 + (1 - day) * 0.2;
        if (direct) {
            // the graphics card paints the still parts anew in every frame, that costs it nothing
            g.setPaint(new GradientPaint(0, 0, top, 0, (float) H, deep)); g.fill(new Rectangle2D.Double(0, 0, W + 2, H));
            if (low > 0) { g.setPaint(new GradientPaint(0, 0, glow, 0, (float) (H * 0.42), noGlow)); g.fill(new Rectangle2D.Double(0, 0, W + 2, H * 0.42)); }
            g.setColor(mix(deep, water, 0.45));
            for (double[] r : rocks) { double x = wrap(r[0]); g.fill(new Ellipse2D.Double(x - r[2], H - 60 - r[1], 2 * r[2], 2 * r[1])); }
        } else {
            // everything that does not move is painted once and reused: water, rocks, darkened corners, sand
            int dw = (int) Math.ceil(pw * at0.getScaleX()), dh = (int) Math.ceil(ph * at0.getScaleY()), key = (int) Math.round(day * 400);
            if (backdrop == null || backdrop.getWidth() != dw || backdrop.getHeight() != dh || key != backKey) {
                backKey = key; double ds = dh / H;
                backdrop = g.getDeviceConfiguration().createCompatibleImage(dw, dh);
                Graphics2D b = backdrop.createGraphics(); b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); b.scale(ds, ds);
                b.setPaint(new GradientPaint(0, 0, top, 0, (float) H, deep)); b.fill(new Rectangle2D.Double(0, 0, W + 2, H));
                if (low > 0) { b.setPaint(new GradientPaint(0, 0, glow, 0, (float) (H * 0.42), noGlow)); b.fill(new Rectangle2D.Double(0, 0, W + 2, H * 0.42)); }
                b.setColor(mix(deep, water, 0.45));
                for (double[] r : rocks) { double x = wrap(r[0]); b.fill(new Ellipse2D.Double(x - r[2], H - 60 - r[1], 2 * r[2], 2 * r[1])); }
                b.setPaint(new RadialGradientPaint((float) (W / 2), (float) (H * 0.45), (float) (Math.max(W, H) * 0.75), new float[] { 0.55f, 1f },
                        new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 170) }));
                b.fill(new Rectangle2D.Double(0, 0, W + 2, H)); b.dispose();
                int sw = (int) Math.ceil((W + 200) * ds), sh = (int) Math.ceil(150 * ds);
                sandStrip = g.getDeviceConfiguration().createCompatibleImage(sw, sh, java.awt.Transparency.TRANSLUCENT);
                b = sandStrip.createGraphics(); b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); b.scale(ds, ds); b.translate(100, -(H - 150));
                Path2D sand = new Path2D.Double(); sand.moveTo(-100, H);
                for (double x = -100; x <= W + 100; x += 20) sand.lineTo(x, bed(x));
                sand.lineTo(W + 100, H); sand.closePath();
                b.setPaint(new GradientPaint(0, (float) (H - 110), mix(mix(new Color(0x0e141c), new Color(0x33444d), day), water, 0.3), 0, (float) H, mix(new Color(0x05080d), new Color(0x121b22), day)));
                b.fill(sand); b.dispose();
            }
            blit(g, at0, backdrop, 0, 0);
        }

        // light from the surface: wide, soft and slow. Each shaft is one long glow that is brightest
        // at the surface and thins out downwards and sideways, so it has no edge at all.
        for (int i = 0; i < 5; i++) {
            double a = (0.11 + 0.02 * Math.sin(t * 0.045 + i * 2.1)) * (0.25 + 0.75 * day + 0.45 * low) * (1 + 0.7 * beat * music);
            float warm = (float) low;
            double mid = (i + 0.5) / 5 * W + Math.sin(t * 0.018 + i * 1.7) * 90, wd = 150 + 30 * Math.sin(t * 0.023 + i);
            java.awt.geom.AffineTransform keep = g.getTransform();
            g.translate(mid, -40); g.rotate(-0.33); g.scale(wd, 860);
            g.setPaint(new RadialGradientPaint(0f, 0f, 1f, new float[] { 0f, 1f }, new Color[] { new Color(0.7f + 0.3f * warm, 0.92f - 0.2f * warm, 1f - 0.5f * warm, (float) Math.min(1, a)), new Color(0.7f + 0.3f * warm, 0.92f - 0.2f * warm, 1f - 0.5f * warm, 0f) }));
            g.fill(new Ellipse2D.Double(-1, -1, 2, 2));
            g.setTransform(keep);
        }
        weeds(g, water, cam, true, dim);

        // everything that swims, far to near
        List<Drawable> all = new ArrayList<>(school); all.addAll(loners); if (cats) all.addAll(prey); all.addAll(jellies); all.addAll(visitors);
        all.sort(Comparator.comparingDouble((Drawable d) -> -d.z()));
        for (Drawable d : all) { double shift = cam * (1 - d.z()); g.translate(-shift, 0); d.paint(g, water, dim); g.translate(shift, 0); }

        // seabed
        if (direct) {
            Path2D sand = new Path2D.Double(); sand.moveTo(-50, H);
            for (double x = -50; x <= W + 50; x += 25) sand.lineTo(x, bed(x + cam));
            sand.lineTo(W + 50, H); sand.closePath();
            g.setPaint(new GradientPaint(0, (float) (H - 110), mix(mix(new Color(0x0e141c), new Color(0x33444d), day), water, 0.3), 0, (float) H, mix(new Color(0x05080d), new Color(0x121b22), day)));
            g.fill(sand);
        } else blit(g, at0, sandStrip, (-100 - cam) * s, (H - 150) * s);
        g.translate(-cam, 0); crab.paint(g, water, dim, bed(crab.x) - 8 * beat * music); g.translate(cam, 0);
        weeds(g, water, cam, false, dim);

        g.translate(-cam, 0);
        Path2D rings = new Path2D.Double(), glints = new Path2D.Double();
        for (double[] b : bubbles) {
            rings.append(new Ellipse2D.Double(b[0] - b[2], b[1] - b[2], 2 * b[2], 2 * b[2]), false);
            glints.append(new Ellipse2D.Double(b[0] - b[2] * 0.5, b[1] - b[2] * 0.55, b[2] * 0.35, b[2] * 0.35), false);
        }
        g.setColor(new Color(1f, 1f, 1f, 0.05f)); g.fill(rings);
        g.setStroke(new BasicStroke(0.7f)); g.setColor(new Color(0.8f, 0.95f, 1f, 0.32f)); g.draw(rings); g.fill(glints);
        g.translate(cam, 0);
        // drifting specks, in three groups of brightness
        Color mote = mix(new Color(0x6ff7e0), Color.WHITE, day);
        Path2D[] speck = { new Path2D.Double(), new Path2D.Double(), new Path2D.Double() };
        for (double[] m : motes) {
            double x = wrap(m[0] - cam * (0.4 + m[4] * 0.8)), size = m[2] * (1 + (1 - day) * 0.35 * Math.sin(t + m[3])) * (1 + 0.6 * beat * music);
            speck[Math.min(2, (int) (m[4] * 3))].append(new Ellipse2D.Double(x, m[1], size, size), false);
        }
        for (int k = 0; k < 3; k++) { g.setColor(new Color(mote.getRed(), mote.getGreen(), mote.getBlue(), (int) (255 * (0.13 + 0.09 * k + (1 - day) * 0.1)))); g.fill(speck[k]); }

        // surface line and vignette
        Path2D surf = new Path2D.Double(); surf.moveTo(0, 0);
        for (double x = 0; x <= W + 20; x += 20) surf.lineTo(x, 34 + 6 * Math.sin(x * 0.012 + t * 0.8) + 3 * Math.sin(x * 0.031 - t * 1.3));
        surf.lineTo(W + 20, 0); surf.closePath();
        g.setColor(new Color(0.75f, 0.93f, 1f, (float) (0.03 + 0.07 * day))); g.fill(surf);
        if (direct) {
            g.setPaint(new RadialGradientPaint((float) (W / 2), (float) (H * 0.45), (float) (Math.max(W, H) * 0.75), new float[] { 0.55f, 1f },
                    new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 170) }));
            g.fill(new Rectangle2D.Double(0, 0, W + 2, H));
        }
    }

    /** Copies a prepared picture straight to the screen, point for point. px and py are panel coordinates. */
    private static void blit(Graphics2D g, java.awt.geom.AffineTransform at0, java.awt.image.BufferedImage img, double px, double py) {
        java.awt.geom.AffineTransform cur = g.getTransform();
        g.setTransform(new java.awt.geom.AffineTransform());
        g.drawImage(img, (int) Math.round(at0.getTranslateX() + px * at0.getScaleX()), (int) Math.round(at0.getTranslateY() + py * at0.getScaleY()), null);
        g.setTransform(cur);
    }

    private double wrap(double x) { double span = W + 400; x %= span; if (x < 0) x += span; return x - 200; }

    private void weeds(Graphics2D g, Color water, double cam, boolean far, double dim) {
        Color[] green = { new Color(0x1d4d47), new Color(0x2a6152), new Color(0x16403f) };
        for (double[] w : weeds) {
            if ((w[3] > 0.2) != far) continue;
            double z = w[3], sc = 1 - 0.45 * z, x = wrap(w[0] - cam * (1 - z)), y = bed(x + cam) + 6, hgt = w[1] * sc * 1.5;
            int n = 9; double[] px = new double[2 * n], py = new double[2 * n]; double cx = x, cy = y, ang = -Math.PI / 2;
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1), wd = (4.5 * sc) * (1 - f * 0.85) + 0.6;
                double nx = -Math.sin(ang), ny = Math.cos(ang);
                px[i] = cx + nx * wd; py[i] = cy + ny * wd; px[2 * n - 1 - i] = cx - nx * wd; py[2 * n - 1 - i] = cy - ny * wd;
                ang = -Math.PI / 2 + Math.sin(t * 0.8 + w[2] + i * 0.55) * 0.38 * (1 + 0.9 * music) * f + Math.sin(t * 0.23 + w[2]) * 0.12;
                cx += Math.cos(ang) * hgt / n; cy += Math.sin(ang) * hgt / n;
            }
            g.setColor(mix(green[(int) w[4]], water, far ? 0.25 + z * 0.6 : 0.08 + dim)); g.fill(smooth(px, py, 2 * n));
        }
    }
}
