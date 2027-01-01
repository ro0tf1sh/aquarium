package aquarium;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** The tank as a landscape in depth: what lives in it and how it behaves. Draws nothing; the picture is made by Stage. Lengths are metres. */
final class Reef extends Habitat {
    /** Many fish of one kind that keep together. */
    static final class Shoal {
        final Breed breed; final List<Fish> fish = new ArrayList<>(); final double near, apart, min, max, front, back, wide;
        double gx, gy, gz, until, whirl; int spin = 1;
        Shoal(Breed breed, double near, double apart, double min, double max, double front, double back, double wide) { this.breed = breed; this.near = near; this.apart = apart; this.min = min; this.max = max; this.front = front; this.back = back; this.wide = wide; }
    }

    /** A jellyfish: place, size, colour, how far its bell has beaten. */
    static final class Medusa { double x, y, z, size, phase, vx, vz, lean, chance; double[] tint; int kind; }

    /** Something fish keep away from. */
    record Scare(double x, double y, double z, double radius, double force) { }

    final Eye eye = new Eye();
    /** The page the television shows. */
    int page;
    /** The hop all fish make on a beat, 0 to 1, soft at its start and its end, and the side they lean to; it changes with every beat. */
    double hop, side = 1; private double before, rise;
    /** The loudness as the swimmers feel it: it follows over seconds, so nobody speeds up and slows down with every bar. */
    double groove;
    final Ground ground;
    final Mesh rock, floor;
    final Growth growth;
    final List<Shoal> shoals = new ArrayList<>();
    final List<Fish> loners = new ArrayList<>(), clowns = new ArrayList<>(), prey = new ArrayList<>();
    final List<Medusa> medusas = new ArrayList<>();
    final List<Guest> visitors = new ArrayList<>();
    /** Eels in the sand: x, y, z, how far out, chance. */
    final List<double[]> eels = new ArrayList<>();
    /** Air: x, y, z, radius, chance. Food: x, y, z, life left. */
    final List<double[]> bubbles = new ArrayList<>(), food = new ArrayList<>();
    final Crawler crab = new Crawler();
    /** Lamps in the water for this moment: x, y, z, reach, red, green, blue. */
    final List<double[]> lamps = new ArrayList<>();
    final List<Scare> scares = new ArrayList<>();
    private final List<double[]> vents = new ArrayList<>(), perches = new ArrayList<>();
    private double[] paw; private double pawT = -99;
    private static final double[][] GLOW = { { 0.25, 0.85, 1.0 }, { 0.62, 0.42, 1.0 }, { 1.0, 0.42, 0.72 }, { 0.35, 1.0, 0.75 } };

    Reef(long seed) {
        super(seed); page = (int) Math.floorMod(seed, 5L);
        ground = new Ground(seed); rock = ground.rock(); floor = ground.floor(); growth = new Growth(ground, rock, seed); eye.look(0, 3.2);
        for (Growth.Kind k : growth.kinds) for (int i = 0; i < k.copies; i++) {
            int o = i * Growth.COPY; double y = k.copy[o + 1]; if (k.surface == Growth.GRASS || k.surface == Growth.STAR || k.copy[o + 2] < -19 || y > 5.6) continue;
            double[] p = { k.copy[o], y + k.copy[o + 3] * 0.7 + 0.25, k.copy[o + 2] + 0.35 }; if (ground.clear(p[0], p[1], p[2]) > 0.3) perches.add(p);
        }
        if (perches.isEmpty()) perches.add(new double[] { 0, 2.5, -9 });
        shoal(Breed.CHROMIS, 85, 1.0, 0.24, 0.22, 1.0, 6.5, 12, 0.6);
        shoal(Breed.SILVER, 170, 1.3, 0.30, 0.55, 1.9, 12, 20, 0.7);
        shoal(Breed.ANTHIAS, 55, 0.9, 0.24, 0.12, 0.7, 7, 13, 0.75);
        Breed[] kinds = { Breed.BLUETANG, Breed.BLUETANG, Breed.BLUETANG, Breed.YELLOWTANG, Breed.YELLOWTANG, Breed.BUTTERFLY, Breed.BUTTERFLY, Breed.EMPEROR, Breed.IDOL, Breed.IDOL, Breed.PARROT, Breed.PARROT, Breed.GROUPER, Breed.LANTERN, Breed.LANTERN, Breed.LANTERN };
        Fish before = null;
        for (Breed b : kinds) {
            double[] p = perches.get(rnd.nextInt(perches.size())); if (before != null && before.breed == b) p = new double[] { before.x + 0.4, before.y + 0.15, before.z };
            Fish f = new Fish(b, 0.85 + 0.3 * rnd.nextDouble(), p, rnd.nextDouble() * 6.28, rnd.nextDouble()); if (before != null && before.breed == b && b != Breed.LANTERN && b != Breed.PARROT) f.leader = before.leader != null ? before.leader : before; else before = f;
            loners.add(f);
        }
        for (double[] a : growth.anemones) for (int i = 0; i < 2 + rnd.nextInt(2); i++) { Fish f = new Fish(Breed.CLOWN, (i == 0 ? 1.15 : 0.7) * (0.75 + a[3] * 0.6), new double[] { a[0], a[1] + a[3] * 1.2, a[2] }, rnd.nextDouble() * 6.28, rnd.nextDouble()); f.gx = a[0]; f.gy = a[1]; f.gz = a[2]; f.stay = a[3]; clowns.add(f); }
        for (int i = 0; i < 5; i++) medusas.add(medusa(true));
        for (int tries = 0, patch = 0; tries < 200 && patch < 3; tries++) {
            double z = -5.2 - 6 * rnd.nextDouble(), x = (rnd.nextDouble() * 2 - 1) * -z * 0.5; if (ground.stoneAt(x, ground.sand(x, z) + 0.2, z) < 1.0) continue;
            patch++; for (int i = 0; i < 9 + rnd.nextInt(5); i++) { double ex = x + rnd.nextGaussian() * 0.6, ez = z + rnd.nextGaussian() * 0.4; if (ground.stoneAt(ex, ground.sand(ex, ez) + 0.1, ez) > 0.25) eels.add(new double[] { ex, ground.sand(ex, ez), ez, 1, rnd.nextDouble() }); }
        }
        for (int tries = 0; tries < 100 && vents.size() < 6; tries++) { double z = -5 - 9 * rnd.nextDouble(), x = (rnd.nextDouble() * 2 - 1) * -z * 0.75; if (ground.stoneAt(x, ground.sand(x, z), z) > 0.1) vents.add(new double[] { x, ground.sand(x, z), z, rnd.nextDouble() * 4 }); }
        if (vents.isEmpty()) vents.add(new double[] { 0, ground.sand(0, -7), -7, 1 });
        crab.start(this);
    }

    private void shoal(Breed b, int many, double near, double apart, double min, double max, double front, double back, double wide) {
        Shoal s = new Shoal(b, near, apart, min, max, front, back, wide); goal(s);
        for (int i = 0; i < many; i++) {
            double[] p = { s.gx + rnd.nextGaussian() * 1.1, s.gy + rnd.nextGaussian() * 0.5, s.gz + rnd.nextGaussian() * 0.9 }; if (ground.clear(p[0], p[1], p[2]) < 0.3) p[1] = Math.min(6.5, p[1] + 2);
            Fish f = new Fish(b, 0.8 + 0.4 * rnd.nextDouble(), p, rnd.nextDouble() * 0.6, rnd.nextDouble()); for (int k = 0; k < 40; k++) free(f, 0.1); s.fish.add(f);
        }
        shoals.add(s);
    }

    /** A place in the open water that can be seen: so far ahead, up to wide of the half picture to the side. */
    double[] spot(double front, double back, double wide, double free) {
        double[] p = null;
        for (int i = 0; i < 40; i++) {
            double d = front + (back - front) * rnd.nextDouble(), a = (rnd.nextDouble() * 2 - 1) * wide * eye.wide * d, b = (rnd.nextDouble() * 1.7 - 0.72) * eye.high * d;
            p = new double[] { eye.x + eye.ahead[0] * d + eye.right[0] * a, eye.y + eye.ahead[1] * d + b, eye.z + eye.ahead[2] * d + eye.right[2] * a };
            p[1] = Math.max(ground.sand(p[0], p[2]) + 0.7, Math.min(6.9, p[1])); if (ground.clear(p[0], p[1], p[2]) > free) return p;
        }
        p[1] = 6; return p;
    }

    private void goal(Shoal s) {
        double[] p;
        if (s.breed == Breed.ANTHIAS) { p = perch(s.front, s.back); p = new double[] { p[0], p[1] + 0.5, p[2] + 0.5 }; s.until = t + 30 + 40 * rnd.nextDouble(); }
        else { p = spot(s.front, s.back, s.wide, 1.0); s.until = t + 7 + 11 * rnd.nextDouble(); }
        // at night the shoals rest lower in the water
        double day = daylight(); s.gx = p[0]; s.gz = p[2]; s.gy = Math.max(ground.sand(p[0], p[2]) + 1.0, p[1] * (0.55 + 0.45 * day));
        // now and then the silver ones form a whirl and circle for a while
        s.whirl = s.breed == Breed.SILVER && rnd.nextDouble() < 0.4 ? 1 : 0; if (s.whirl > 0) s.until += 16; if (rnd.nextBoolean()) s.spin = -s.spin;
    }

    /** A place close to something that grows, as far away as wanted and within sight. */
    private double[] perch(double front, double back) {
        double[] p = null; for (int i = 0; i < 60; i++) { p = perches.get(rnd.nextInt(perches.size())); double d = eye.deep(p[0], p[1], p[2]); if (d > front && d < back && Math.abs(eye.side(p[0], p[1], p[2])) < eye.wide * d * 0.9) return p; }
        return p;
    }

    private Medusa medusa(boolean anywhere) {
        Medusa m = new Medusa(); double[] p = spot(5.5, 15, 0.9, 1.0); double side = rnd.nextBoolean() ? 1 : -1; m.x = p[0]; m.y = anywhere ? Math.max(2.8, p[1]) : 3 + 2 * rnd.nextDouble(); m.z = p[2];
        if (!anywhere) m.x = eye.x + side * (eye.wide * -m.z + 1.5);
        m.vx = -side * (0.03 + 0.05 * rnd.nextDouble()); m.vz = 0.02 * rnd.nextGaussian(); m.size = 0.20 + 0.24 * Math.pow(rnd.nextDouble(), 1.5); m.phase = rnd.nextDouble() * 6; m.chance = rnd.nextDouble(); m.tint = GLOW[rnd.nextInt(GLOW.length)]; m.kind = rnd.nextInt(3) == 0 ? 1 : 0;
        return m;
    }

    @Override void aspect(double ratio) { eye.aspect = ratio; eye.look(t, 3.2); }
    @Override protected int guests() { return visitors.size(); }

    @Override boolean summon(String name) {
        Guest g = Guest.named(name, this); if (g == null) return false;
        visitors.add(g); return true;
    }

    /** Where the pointer is. Only the cat cinema cares: otherwise the mouse leaves no trace in the water. */
    @Override void pawAt(double px, double py, double pw, double ph) {
        if (pw <= 0 || ph <= 0) return;
        double[] d = eye.through(px / pw, py / ph); paw = new double[] { eye.x, eye.y, eye.z, d[0], d[1], d[2] }; pawT = t;
    }

    @Override void feed(double px, double py, double pw, double ph) {
        if (pw <= 0 || ph <= 0) return;
        double[] d = eye.through(px / pw, py / ph); double k = 7.5;
        for (int i = 0; i < 16 && food.size() < 120; i++) { double x = eye.x + d[0] * k + rnd.nextGaussian() * 0.25, z = eye.z + d[2] * k + rnd.nextGaussian() * 0.25, y = Math.min(Ground.SURFACE - 0.5, eye.y + d[1] * k + 0.3 * rnd.nextDouble()); if (ground.clear(x, y, z) > 0.1) food.add(new double[] { x, y, z, 24, rnd.nextDouble() }); }
    }

    void bubble(double x, double y, double z, double r) { if (bubbles.size() < 420) bubbles.add(new double[] { x, y, z, r, rnd.nextDouble() * 6 }); }

    /** Whatever drove it there: a fish slides along the stone, never through it, and stays under the surface. */
    private void free(Fish f, double dt) {
        double top = Ground.SURFACE - 0.15; if (f.y > top) { f.y = top; f.vy = Math.min(0, f.vy); }
        double keep = 0.05 + f.size * 0.2, c = ground.clear(f.x, f.y, f.z); if (c >= keep) return;
        double[] n = ground.away(f.x, f.y, f.z); double k = Math.min(keep - c, 2.5 * dt); f.x += n[0] * k; f.y += n[1] * k; f.z += n[2] * k;
        double in = f.vx * n[0] + f.vy * n[1] + f.vz * n[2]; if (in < 0) { f.vx -= in * n[0]; f.vy -= in * n[1]; f.vz -= in * n[2]; }
    }

    /** What pushes a body of this size away from stone and sand and from whatever frightens it. Returns whether it is frightened. */
    private boolean shun(Fish f, double[] a, double fear) {
        double keep = 0.28 + f.size * 0.7, c = ground.clear(f.x, f.y, f.z);
        if (c < keep) { double[] n = ground.away(f.x, f.y, f.z); double k = (keep - c) / keep * (c < 0.08 ? 14 : 5); a[0] += n[0] * k; a[1] += n[1] * k; a[2] += n[2] * k; }
        double top = Ground.SURFACE - 0.7; if (f.y > top) a[1] -= (f.y - top) * 5; double d = eye.deep(f.x, f.y, f.z); if (d < 2.4) a[2] -= (2.4 - d) * 3;
        boolean afraid = false;
        for (Scare s : scares) { double dx = f.x - s.x, dy = f.y - s.y, dz = f.z - s.z, q = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6; if (q < s.radius) { double k = (1 - q / s.radius) * s.force * fear; a[0] += dx / q * k; a[1] += dy / q * k * 0.6; a[2] += dz / q * k; afraid = true; } }
        return afraid;
    }

    @Override void step(double dt) {
        advance(dt); if (beat > before + 0.2) side = -side; before = beat; rise += (beat * music - rise) * (1 - Math.exp(-dt * 11)); hop += (1.8 * rise - hop) * (1 - Math.exp(-dt * 11)); if (hop < 1e-4) hop = 0; groove += (music - groove) * (1 - Math.exp(-dt / 2.5)); if (groove < 1e-4) groove = 0; eye.look(t, 3.2); double day = daylight(), night = Math.max(0, 1 - day * 2.2);
        for (; bursts > 0; bursts--) { double[] v = vents.get(rnd.nextInt(vents.size())); for (int k = 0, n = 5 + rnd.nextInt(5); k < n; k++) bubble(v[0] + rnd.nextGaussian() * 0.10, v[1] + 0.05 + 0.10 * k, v[2] + rnd.nextGaussian() * 0.10, 0.012 + 0.030 * rnd.nextDouble()); }
        schedule(); scares.clear(); lamps.clear();
        for (Iterator<Guest> it = visitors.iterator(); it.hasNext();) { Guest g = it.next(); g.step(dt, this); if (g.done) it.remove(); }
        if (cats && paw != null && t - pawT < 1) { double k = 5; scares.add(new Scare(paw[0] + paw[3] * k, paw[1] + paw[4] * k, paw[2] + paw[5] * k, 1.9, 26)); }
        for (Shoal s : shoals) swim(s, dt, day);
        for (Fish f : loners) wander(f, dt, day);
        for (Fish f : clowns) dance(f, dt);
        if (cats) hunt(dt); else prey.clear();
        for (int i = 0; i < medusas.size(); i++) {
            Medusa m = medusas.get(i); double b = hop; m.phase += dt * (1.35 + 0.35 * m.chance) * (1 + 1.5 * b); double push = Math.max(0, Math.sin(m.phase));
            m.y += (0.26 * push * push - 0.062) * (0.6 + m.size) * dt; m.x += m.vx * dt; m.z += m.vz * dt; m.lean += (m.vx * 4 - m.lean) * dt;
            if (m.y > 6.6) m.phase = Math.PI + 0.01; double c = ground.clear(m.x, m.y - m.size * 1.5, m.z); if (c < 0.8) { double[] n = ground.away(m.x, m.y - m.size * 1.5, m.z); m.x += n[0] * 0.10 * dt; m.y += 0.12 * dt; m.z += n[2] * 0.10 * dt; }
            double g = (0.10 + 1.1 * night) * (1 + 0.8 * b) * m.size * 5; lamps.add(new double[] { m.x, m.y, m.z, 4.5, m.tint[0] * g, m.tint[1] * g, m.tint[2] * g });
            double d = eye.deep(m.x, m.y, m.z); if (Math.abs(eye.side(m.x, m.y, m.z)) > eye.wide * Math.max(1, d) + 2.5 || d < 3) medusas.set(i, medusa(false));
        }
        for (double[] e : eels) {
            double want = 1; for (Scare s : scares) if (Math.hypot(s.x - e[0], s.z - e[2]) < s.radius) want = 0.05; for (Fish f : loners) if (Math.abs(f.x - e[0]) < 0.7 && Math.abs(f.z - e[2]) < 0.7 && f.y < e[1] + 1.0) want = Math.min(want, 0.12);
            if (cats && paw != null && t - pawT < 1) { double k = (e[2] - paw[2]) / paw[5]; if (Math.hypot(paw[0] + paw[3] * k - e[0], paw[1] + paw[4] * k - e[1] - 0.2) < 0.9) want = 0.05; }
            e[3] += (want - e[3]) * Math.min(1, dt * (want < e[3] ? 7 : 0.35 + 0.3 * e[4]));
        }
        crab.step(dt, this);
        for (double[] v : vents) { v[3] -= dt; if (v[3] < 0) { v[3] = rnd.nextDouble() < 0.72 ? 0.12 + rnd.nextDouble() * 0.3 : 4 + rnd.nextDouble() * 9; bubble(v[0], v[1], v[2], 0.010 + 0.028 * rnd.nextDouble()); } }
        for (Iterator<double[]> it = bubbles.iterator(); it.hasNext();) { double[] b = it.next(); b[1] += (0.28 + b[3] * 9) * dt; b[0] += Math.sin(t * 5 + b[4]) * 0.10 * dt; b[2] += Math.cos(t * 4.3 + b[4]) * 0.08 * dt; b[3] += dt * 0.0012; if (b[1] > Ground.SURFACE - 0.05) it.remove(); }
        for (Iterator<double[]> it = food.iterator(); it.hasNext();) { double[] f = it.next(); f[3] -= dt; f[1] -= 0.11 * dt; f[0] += Math.sin(t + f[4] * 9) * 0.05 * dt; if (f[3] <= 0 || ground.clear(f[0], f[1], f[2]) < 0.02) it.remove(); }
    }

    private double[] foodFor(Fish f, double far) { double[] best = null; double d = far * far; for (double[] p : food) { double q = (p[0] - f.x) * (p[0] - f.x) + (p[1] - f.y) * (p[1] - f.y) + (p[2] - f.z) * (p[2] - f.z); if (q < d) { d = q; best = p; } } if (best != null && d < 0.035) { best[3] = 0; } return best; }

    private void swim(Shoal s, double dt, double day) {
        List<Fish> l = s.fish; int n = l.size(); double mx = 0, my = 0, mz = 0; for (Fish f : l) { mx += f.x; my += f.y; mz += f.z; } mx /= n; my /= n; mz /= n;
        if (t > s.until || s.whirl == 0 && s.breed != Breed.ANTHIAS && Math.hypot(mx - s.gx, mz - s.gz) < 1.0) goal(s);
        double calm = (0.55 + 0.45 * day) * (1 + 0.75 * groove), near2 = s.near * s.near; double[] a = new double[3]; boolean hover = s.breed == Breed.ANTHIAS;
        for (int i = 0; i < n; i++) {
            Fish f = l.get(i); double sx = 0, sy = 0, sz = 0, ax = 0, ay = 0, az = 0, cx = 0, cy = 0, cz = 0; int k = 0;
            for (int j = 0; j < n; j++) {
                if (j == i) continue; Fish o = l.get(j); double dx = o.x - f.x, dy = (o.y - f.y) * 1.5, dz = o.z - f.z, d2 = dx * dx + dy * dy + dz * dz; if (d2 > near2) continue;
                double d = Math.sqrt(d2) + 1e-6; if (d < s.apart) { double q = (s.apart - d) / s.apart / d; sx -= dx * q; sy -= dy * q; sz -= dz * q; }
                ax += o.vx; ay += o.vy; az += o.vz; cx += o.x; cy += o.y; cz += o.z; k++;
            }
            a[0] = sx * 2.2; a[1] = sy * 1.6; a[2] = sz * 2.2;
            if (k > 0) { double c = hover ? 0.15 : 0.32, g = hover ? 0.35 : 1.5; a[0] += (ax / k - f.vx) * g + (cx / k - f.x) * c; a[1] += (ay / k - f.vy) * g + (cy / k - f.y) * c; a[2] += (az / k - f.vz) * g + (cz / k - f.z) * c; }
            double gx = s.gx - f.x, gy = s.gy - f.y, gz = s.gz - f.z, gl = Math.sqrt(gx * gx + gy * gy + gz * gz) + 1e-6, pull = hover ? 0.5 * Math.max(0, gl - 0.7 - f.chance) : 0.55;
            if (s.whirl > 0) {
                double r = Math.hypot(gx, gz) + 1e-6, want = 0.8 + 1.3 * f.chance, out = (r - want) * 1.3; a[0] += gx / r * out - gz / r * 1.5 * s.spin; a[2] += gz / r * out + gx / r * 1.5 * s.spin; a[1] += (gy + (f.chance * 7 % 1 - 0.5) * 2.2) * 0.6;
            } else { a[0] += gx / gl * pull; a[1] += gy / gl * pull * (hover ? 1 : 0.8); a[2] += gz / gl * pull; }
            f.mood += rnd.nextGaussian() * Math.sqrt(dt) * 1.1; a[0] += Math.cos(f.mood) * (hover ? 0.28 : 0.22); a[2] += Math.sin(f.mood) * (hover ? 0.2 : 0.16); a[1] += Math.sin(f.mood * 1.7) * 0.1 - f.vy * 0.5;
            double[] eat = food.isEmpty() || s.breed == Breed.SILVER ? null : foodFor(f, 5); if (eat != null) { double ex = eat[0] - f.x, ey = eat[1] - f.y, ez = eat[2] - f.z, el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-6; a[0] += ex / el * 3; a[1] += ey / el * 3; a[2] += ez / el * 3; }
            boolean afraid = shun(f, a, 1); f.dart = afraid ? 1 : Math.max(0, f.dart - dt * 0.8);
            if (hover && !afraid && eat == null) { a[0] -= f.vx * 0.7; a[2] -= f.vz * 0.7; }
            f.move(dt, a[0], a[1], a[2], s.min * calm, s.max * calm * (1 + 1.6 * f.dart + (eat != null ? 0.6 : 0)), 5 + 4 * f.dart, 0.55); free(f, dt); shade(f, i, dt);
        }
    }

    /** How much sun falls on a fish; looked up now and then, in turns. */
    private void shade(Fish f, int i, double dt) { if (((int) (t * 30) + i) % 8 == 0) f.sun += (ground.sun(f.x, f.y, f.z) - f.sun) * Math.min(1, dt * 8 * 4); }

    /** A single fish goes about its day: swims to a coral, picks at it, looks around, moves on. */
    private void wander(Fish f, double dt, double day) {
        double[] a = { 0, 0, 0 }; double cruise = (0.22 + 0.32 * f.size) * (0.6 + 0.4 * day) * (1 + 0.5 * groove), max = cruise;
        boolean lantern = f.breed == Breed.LANTERN;
        if (f.leader != null) { double w = f.chance * 6.28 + t * 0.12; f.gx = f.leader.x - f.leader.fx * 0.5 + Math.cos(w) * 0.45; f.gy = f.leader.y + 0.25 * Math.sin(w * 1.7); f.gz = f.leader.z - f.leader.fz * 0.5 + Math.sin(w) * 0.4; max = cruise * 1.5; f.grazing = f.leader.grazing && Math.sin(w * 3) > 0; }
        double[] eat = food.isEmpty() ? null : foodFor(f, 7);
        double dx = f.gx - f.x, dy = f.gy - f.y, dz = f.gz - f.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
        if (eat != null) { dx = eat[0] - f.x; dy = eat[1] - f.y; dz = eat[2] - f.z; d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6; max = cruise * 2.6; f.grazing = false; f.stay = 0; }
        else if (f.leader == null) {
            double ahead = eye.deep(f.x, f.y, f.z); boolean lost = Math.abs(eye.side(f.x, f.y, f.z)) > eye.wide * ahead + 2.5 && f.stay <= 0 && Math.abs(eye.side(f.gx, f.gy, f.gz)) > eye.wide * eye.deep(f.gx, f.gy, f.gz);
            if (d < 0.35 + f.size * 0.4 && f.stay <= 0) { f.stay = 2.5 + 6 * rnd.nextDouble(); f.grazing = !lantern && f.breed != Breed.GROUPER && rnd.nextDouble() < 0.75; }
            if (f.stay > 0) { f.stay -= dt; if (f.stay <= 0) lost = true; }
            if (lost) {
                f.grazing = false; double[] p;
                // some cross the open water, now and then one comes close to the glass; most keep to the corals
                if (lantern || rnd.nextDouble() < 0.34) p = rnd.nextDouble() < 0.3 ? spot(2.9, 4.5, 0.8, 0.5) : spot(5, 13, 1.1, 0.6); else p = perch(4.5, 15);
                f.gx = p[0]; f.gy = p[1]; f.gz = p[2];
            }
        }
        double go = f.grazing && eat == null ? 0.25 : Math.min(1, d / 0.8); a[0] = (dx / d * max * go - f.vx) * 1.6; a[1] = (dy / d * max * go - f.vy) * 1.6; a[2] = (dz / d * max * go - f.vz) * 1.6;
        if (f.leader == null && f.stay > 0 && eat == null) { f.mood += dt * 0.5; a[0] += Math.cos(f.mood) * 0.12; a[2] += Math.sin(f.mood) * 0.12; }
        f.dart = shun(f, a, 1) ? 1 : Math.max(0, f.dart - dt); if (f.dart > 0.9) { f.stay = 0; f.grazing = false; }
        f.move(dt, a[0], a[1], a[2], 0.05, max * (1 + 2.2 * f.dart), 2.6 + 2 * f.dart, 0.6); free(f, dt);
        // picking at the coral: head down, with small nods
        if (f.grazing) { double p = -0.42 - 0.16 * Math.sin(t * 3.1 + f.chance * 9), fl = Math.hypot(f.fx, f.fz) + 1e-9, y = f.fy + (Math.sin(p) - f.fy) * Math.min(1, dt * 2.6), c = Math.sqrt(1 - y * y); f.fx = f.fx / fl * c; f.fz = f.fz / fl * c; f.fy = y; }
        shade(f, (int) (f.chance * 97), dt);
    }

    /** A clownfish never leaves its anemone. When something large comes by it dives in between the arms. */
    private void dance(Fish f, double dt) {
        boolean hide = false; for (Scare s : scares) if (Math.sqrt(Math.pow(s.x - f.gx, 2) + Math.pow(s.y - f.gy, 2) + Math.pow(s.z - f.gz, 2)) < s.radius + 2.0) hide = true;
        double r = f.stay, w = t * (0.5 + 0.35 * f.chance) + f.chance * 40, ox = Math.sin(w) * r * 0.75 + 0.25 * r * Math.sin(w * 2.3), oz = Math.cos(w * 0.83) * r * 0.55 + r * 0.25, oy = r * (1.25 + 0.35 * Math.sin(w * 1.31 + 1)); if (hide) { ox *= 0.3; oz *= 0.3; oy = r * 0.72; }
        double k = hide ? 7 : 2.4; f.move(dt, (f.gx + ox - f.x) * k - f.vx * 2.2, (f.gy + oy - f.y) * k - f.vy * 2.2, (f.gz + oz - f.z) * k - f.vz * 2.2, 0.02, hide ? 1.1 : 0.42, 5, 0.9); free(f, dt); f.beat = Math.max(f.beat, 0.85); shade(f, (int) (f.chance * 97), dt);
    }

    /** The cat cinema: bright fish near the glass that dash, coast and flee. */
    private void hunt(double dt) {
        if (prey.isEmpty()) for (int i = 0; i < 3; i++) { Fish f = new Fish(Breed.PREY, 0.9 + 0.25 * rnd.nextDouble(), spot(4.2, 5.8, 0.7, 0.5), rnd.nextDouble() * 6.28, rnd.nextDouble()); prey.add(f); }
        double[] a = new double[3];
        for (Fish f : prey) {
            a[0] = a[1] = a[2] = 0; double d = eye.deep(f.x, f.y, f.z), side = eye.side(f.x, f.y, f.z), half = eye.wide * d, over = eye.over(f.x, f.y, f.z), tall = eye.high * d;
            f.mood += rnd.nextGaussian() * Math.sqrt(dt) * 1.5;
            if (f.dart > 0) { f.dart -= dt; a[0] += Math.cos(f.mood) * 9; a[1] += Math.sin(f.mood * 1.3) * 3; a[2] += Math.sin(f.mood) * 2; }
            else { if (rnd.nextDouble() < dt * 0.35) { f.dart = 0.35 + 0.35 * rnd.nextDouble(); f.mood = Math.abs(side) > half * 0.6 ? (side > 0 ? Math.PI : 0) + rnd.nextGaussian() * 0.5 : rnd.nextDouble() * 6.28; } a[0] += Math.cos(f.mood) * 0.5 - f.vx * 0.9; a[1] += Math.sin(f.mood * 1.3) * 0.25 - f.vy * 1.2; a[2] += Math.sin(f.mood) * 0.3 - f.vz * 0.9; }
            for (Fish o : prey) if (o != f) { double q = Math.hypot(o.x - f.x, o.y - f.y) + 1e-6; if (q < 1.0) { a[0] -= (o.x - f.x) / q * (1 - q) * 3; a[1] -= (o.y - f.y) / q * (1 - q) * 3; } }
            if (d > 6) a[2] += (d - 6) * 4; if (d < 3.8) a[2] -= (3.8 - d) * 6;
            shun(f, a, 1.4);
            // it stays in the picture, however hard it is chased
            double m = 0.35 + f.size, e = half - m; if (Math.abs(side) > e - 0.5) a[0] -= Math.signum(side) * (Math.abs(side) - e + 0.5) * 30; if (over > tall - m - 0.3) a[1] -= (over - tall + m + 0.3) * 30; if (over < -tall + m + 0.3) a[1] += (-tall + m + 0.3 - over) * 30;
            f.move(dt, a[0], a[1], a[2], 0.35, 3.0, 8, 0.8); free(f, dt); if (Math.abs(side) > e + 0.25) f.x -= Math.signum(side) * (Math.abs(side) - e - 0.25); if (over > tall - 0.25) f.y -= over - tall + 0.25; double low = ground.sand(f.x, f.z) + 0.2; if (f.y < low) f.y = low; f.sun = 1;
        }
    }
}
