package aquarium;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Everything that grows on the reef: the shapes of corals, sponges and grass, and the places where they stand. */
final class Growth {
    /** What a surface looks like close up. The numbers are known to the shader static.frag. */
    static final int POLYPS = 0, BRAIN = 1, SPONGE = 2, GRASS = 3, ANEMONE = 4, FAN = 5, PLATE = 6, STAR = 7, CLAM = 8;
    /** Numbers of one copy: place and size (4), turn (4), colour and chance (4), open water, sun, sway, surface (4). */
    static final int COPY = 16;

    /** One shape and all its copies. */
    static final class Kind {
        final Mesh mesh, far; final int surface; final double sway; float[] copy = new float[COPY * 16]; int copies;
        Kind(Mesh mesh, Mesh far, int surface, double sway) { this.mesh = mesh; this.far = far; this.surface = surface; this.sway = sway; }
    }

    final List<Kind> kinds = new ArrayList<>();
    /** Where the anemones stand: x, y, z and how wide they are. Clownfish live there. */
    final List<double[]> anemones = new ArrayList<>();
    /** Free places on the sand, for crab and eels. */
    private Random r;
    /** True while the simpler twin of a shape is made, the one that stands far away. */
    private boolean coarse;
    private final Ground ground;
    private static final double[] WHITE = { 1, 1, 1 };

    /** A colour as the eye knows it, turned into amounts of light. */
    static double[] hue(int rgb) { return new double[] { light(rgb >> 16 & 255), light(rgb >> 8 & 255), light(rgb & 255) }; }
    private static double light(int c) { return Math.pow(c / 255.0, 2.2); }

    private static final double[][] STONY = { hue(0xd98a4a), hue(0xb86fa8), hue(0x8fae4e), hue(0xe0b25a), hue(0x6f86c9), hue(0xd9697a), hue(0x62b39a), hue(0xc9a98a) },
            SOFT = { hue(0xe0577f), hue(0xe88a3c), hue(0xa35cc4), hue(0xd6c25a), hue(0xc43d4a) }, FANS = { hue(0xb33a6b), hue(0xd9602f), hue(0x7d3fa8), hue(0xd9a52f) },
            TUBES = { hue(0xe8b62e), hue(0x8c5fc0), hue(0xd9622c), hue(0x4f8fc4) }, GREEN = { hue(0x4a6e33), hue(0x66793a), hue(0x35634a) };

    Growth(Ground ground, Mesh rock, long seed) {
        this.ground = ground; r = new Random(seed * 17 + 3);
        Kind[] stag = { kind(() -> staghorn(5), POLYPS, 0), kind(() -> staghorn(5), POLYPS, 0), kind(() -> staghorn(4), POLYPS, 0) }, table = { kind(() -> table(), POLYPS, 0), kind(() -> table(), POLYPS, 0) },
               brain = { kind(() -> boulder(0.2), BRAIN, 0), kind(() -> boulder(0.1), POLYPS, 0) }, tubes = { kind(() -> tubes(), SPONGE, 0.15), kind(() -> tubes(), SPONGE, 0.15) }, fan = { kind(() -> fan(), FAN, 1), kind(() -> fan(), FAN, 1) },
               cabbage = { kind(() -> cabbage(), PLATE, 0), kind(() -> cabbage(), PLATE, 0) }, fingers = { kind(() -> fingers(), ANEMONE, 0.6), kind(() -> fingers(), ANEMONE, 0.6) }, grass = { kind(() -> grass(), GRASS, 1.3), kind(() -> grass(), GRASS, 1.3) };
        Kind anemone = kind(() -> anemone(), ANEMONE, 1), urchin = kind(() -> urchin(), STAR, 0), star = kind(() -> starfish(), STAR, 0), clam = kind(() -> clam(), CLAM, 0), pebble = kind(() -> boulder(0.3), STAR, 0), weed = kind(() -> kelp(), GRASS, 2.2);

        // ---- on the rock, in gardens: one kind and one colour close together, as corals grow
        int n = rock.points; float[] v = rock.v; List<int[]> open = new ArrayList<>();
        for (int i = 0; i < n; i++) { int o = i * Mesh.STRIDE; if (v[o + 9] > 0.42 && v[o + 1] > ground.sand(v[o], v[o + 2]) + 0.12 && v[o + 1] < Ground.SURFACE - 1.3) open.add(new int[] { o }); }
        java.util.Map<Long, List<Integer>> near = new java.util.HashMap<>();
        for (int[] p : open) near.computeIfAbsent(key(v[p[0]], v[p[0] + 1], v[p[0] + 2]), k -> new ArrayList<>()).add(p[0]);
        List<double[]> taken = new ArrayList<>();
        for (int g = 0; g < 1500 && !open.isEmpty(); g++) {
            int c = open.get(r.nextInt(open.size()))[0]; double cz = v[c + 2];
            // the far reef needs less, it lies in the haze
            if (r.nextDouble() > (cz > -18 ? 1 : 0.45) * (Math.abs(v[c]) > 17 ? 0.6 : 1)) continue;
            double up = v[c + 4], roll = r.nextDouble(), size; Kind[] k; double[][] paint; double wide; int many; boolean upright = true;
            if (up > 0.45) {
                if (roll < 0.30) { k = stag; paint = STONY; size = 0.72; wide = 1.2; many = 3 + r.nextInt(6); }
                else if (roll < 0.42) { k = table; paint = STONY; size = 0.95; wide = 1.5; many = 1 + r.nextInt(3); }
                else if (roll < 0.55) { k = brain; paint = STONY; size = 0.42; wide = 1.0; many = 2 + r.nextInt(4); upright = false; }
                else if (roll < 0.72) { k = fingers; paint = SOFT; size = 0.5; wide = 1.0; many = 4 + r.nextInt(7); }
                else if (roll < 0.84) { k = cabbage; paint = STONY; size = 0.72; wide = 1.1; many = 2 + r.nextInt(3); }
                else if (roll < 0.91) { k = tubes; paint = TUBES; size = 0.62; wide = 0.8; many = 2 + r.nextInt(3); }
                else { k = fan; paint = FANS; size = 0.95; wide = 1.1; many = 1 + r.nextInt(3); }
            } else if (up > -0.2) {
                if (roll < 0.35) { k = fan; paint = FANS; size = 0.85; wide = 1.3; many = 1 + r.nextInt(3); upright = false; }
                else if (roll < 0.6) { k = cabbage; paint = STONY; size = 0.62; wide = 1.0; many = 2 + r.nextInt(4); upright = false; }
                else if (roll < 0.8) { k = fingers; paint = SOFT; size = 0.42; wide = 0.9; many = 4 + r.nextInt(5); upright = false; }
                else { k = tubes; paint = TUBES; size = 0.5; wide = 0.8; many = 2 + r.nextInt(3); upright = false; }
            } else { k = fingers; paint = SOFT; size = 0.3; wide = 0.8; many = 3 + r.nextInt(5); upright = false; }
            double[] tone = paint[r.nextInt(paint.length)]; Kind one = k[r.nextInt(k.length)];
            for (int i = 0; i < many; i++) {
                int o = i == 0 ? c : pick(near, v, c, wide); if (o < 0) continue;
                double s = size * (0.6 + 0.75 * r.nextDouble()), px = v[o], py = v[o + 1], pz = v[o + 2], own = s * 0.5; boolean free = true;
                for (double[] q : taken) if (sq(q[0] - px) + sq(q[1] - py) + sq(q[2] - pz) < sq(own + q[3])) { free = false; break; }
                if (!free) continue;
                taken.add(new double[] { px, py, pz, own * 0.7 });
                double[] nn = { v[o + 3], v[o + 4], v[o + 5] }, dir = one.surface == POLYPS && one.mesh == table[0].mesh || one.mesh == table[1].mesh ? Ground.unit(nn[0] * 0.15, 1, nn[2] * 0.25 + 0.06) : upright ? Ground.unit(nn[0] * 0.5, nn[1] * 0.5 + 0.8, nn[2] * 0.5) : Ground.unit(nn[0], nn[1] + 0.35, nn[2]);
                // a fan turns its face to the eye, more or less
                place(one, px - nn[0] * 0.05 * s, py - nn[1] * 0.05 * s, pz - nn[2] * 0.05 * s, s, dir, one.surface == FAN ? r.nextGaussian() * 0.45 : r.nextDouble() * 6.28, vary(tone), v[o + 9], v[o + 10]);
            }
        }
        // anemones: always some in sight, on ledges that face the eye
        List<double[]> ledge = new ArrayList<>();
        for (int[] p : open) { int o = p[0]; if (v[o + 4] > 0.6 && v[o + 2] > -13.5 && v[o + 2] < -6 && Math.abs(v[o]) < 0.62 * -v[o + 2] && v[o + 1] < 4.2 && v[o + 9] > 0.6) ledge.add(new double[] { v[o], v[o + 1], v[o + 2], v[o + 3], v[o + 4], v[o + 5], v[o + 9], v[o + 10] }); }
        for (int tries = 0; tries < 300 && anemones.size() < 4 && !ledge.isEmpty(); tries++) {
            double[] p = ledge.get(r.nextInt(ledge.size())); boolean free = true;
            for (double[] q : anemones) if (sq(q[0] - p[0]) + sq(q[2] - p[2]) < 9) free = false;
            if (!free) continue;
            double s = 0.42 + 0.16 * r.nextDouble(); clear(p, s * 0.9);
            place(anemone, p[0], p[1], p[2], s, Ground.unit(p[3] * 0.4, 1, p[5] * 0.4), r.nextDouble() * 6.28, r.nextBoolean() ? hue(0xc9b48a) : hue(0xa6b07a), p[6], p[7]);
            anemones.add(new double[] { p[0], p[1], p[2], s });
        }
        for (int i = 0; i < 26 && !open.isEmpty(); i++) { int o = open.get(r.nextInt(open.size()))[0]; if (v[o + 2] < -16) continue; place(i % 3 == 0 ? urchin : star, v[o], v[o + 1], v[o + 2], i % 3 == 0 ? 0.16 : 0.17, new double[] { v[o + 3], v[o + 4], v[o + 5] }, r.nextDouble() * 6, i % 3 == 0 ? hue(0x2a2030) : SOFT[r.nextInt(SOFT.length)], v[o + 9], v[o + 10]); }

        // ---- on the sand
        for (int g = 0; g < 30; g++) {
            double z = -6.2 - 15 * Math.pow(r.nextDouble(), 1.2), x = (r.nextDouble() * 2 - 1) * (4 - z * 0.95);
            for (int i = 0, many = 8 + r.nextInt(16); i < many; i++) onSand(grass[r.nextInt(2)], x + r.nextGaussian() * 0.55, z + r.nextGaussian() * 0.45, 0.28 + 0.34 * r.nextDouble(), GREEN[g % GREEN.length], 0.12);
        }
        for (int g = 0; g < 9; g++) { double z = -8.5 - 13 * r.nextDouble(), x = (r.nextBoolean() ? 1 : -1) * (-z * (0.35 + 0.6 * r.nextDouble())); for (int i = 0; i < 3 + r.nextInt(4); i++) onSand(weed, x + r.nextGaussian() * 0.5, z + r.nextGaussian() * 0.4, 0.7 + 0.5 * r.nextDouble(), hue(0x7f7a2c), 0.15); }
        for (int i = 0; i < 260; i++) { double z = -2.5 - 20 * r.nextDouble(); onSand(pebble, (r.nextDouble() * 2 - 1) * (3 - z), z, 0.02 + 0.10 * Math.pow(r.nextDouble(), 3), i % 4 == 0 ? hue(0xd9c9b0) : hue(0x8a7f74), -1); }
        for (int i = 0; i < 9; i++) { double z = -4 - 8 * r.nextDouble(); onSand(star, (r.nextDouble() * 2 - 1) * (1 - z * 0.6), z, 0.16 + 0.08 * r.nextDouble(), SOFT[r.nextInt(SOFT.length)], 0); }
        for (int i = 0; i < 4; i++) { double z = -5.5 - 6 * r.nextDouble(); onSand(clam, (r.nextDouble() * 2 - 1) * (1 - z * 0.6), z, 0.28 + 0.14 * r.nextDouble(), i % 2 == 0 ? hue(0x2f8fd0) : hue(0x35a894), 0.3); }
    }

    private Kind kind(java.util.function.Supplier<Mesh> shape, int surface, double sway) {
        // both twins are made from the same chances, so that nothing changes its form when the eye comes closer
        Random own = r; long chance = own.nextLong(); r = new Random(chance); Mesh near = shape.get(); coarse = true; r = new Random(chance); Mesh far = shape.get(); coarse = false; r = own;
        Kind k = new Kind(near, far, surface, sway); kinds.add(k); return k; }
    private static double sq(double a) { return a * a; }
    private static long key(double x, double y, double z) { return (long) Math.floor(x) * 73856093L ^ (long) Math.floor(y) * 19349663L ^ (long) Math.floor(z) * 83492791L; }

    private int pick(java.util.Map<Long, List<Integer>> near, float[] v, int c, double wide) {
        for (int t = 0; t < 6; t++) {
            List<Integer> l = near.get(key(v[c] + r.nextGaussian() * wide * 0.6, v[c + 1] + r.nextGaussian() * wide * 0.35, v[c + 2] + r.nextGaussian() * wide * 0.6));
            if (l != null) return l.get(r.nextInt(l.size()));
        }
        return -1;
    }

    private double[] vary(double[] c) { double k = 0.75 + 0.5 * r.nextDouble(); return new double[] { c[0] * k * (0.9 + 0.2 * r.nextDouble()), c[1] * k * (0.9 + 0.2 * r.nextDouble()), c[2] * k * (0.9 + 0.2 * r.nextDouble()) }; }

    /** Takes away what would grow through the place p. */
    private void clear(double[] p, double wide) {
        for (Kind k : kinds) for (int i = 0; i < k.copies; i++) {
            int o = i * COPY; if (sq(k.copy[o] - p[0]) + sq(k.copy[o + 1] - p[1]) + sq(k.copy[o + 2] - p[2]) > sq(wide + k.copy[o + 3] * 0.6)) continue;
            k.copies--; System.arraycopy(k.copy, k.copies * COPY, k.copy, o, COPY); i--;
        }
    }

    private void onSand(Kind k, double x, double z, double s, double[] tone, double free) {
        double y = ground.sand(x, z); if (ground.stoneAt(x, y + 0.05, z) < Math.max(0, free)) return;
        double[] up = { 0, 1, 0 }; place(k, x, y - (free < 0 ? s * 0.2 : 0.01), z, s, up, r.nextDouble() * 6.28, vary(tone), ground.openness(x, y + 0.05, z, up), ground.sun(x, y + 0.1, z));
    }

    /** Puts one copy down: its own up turned towards dir, then spun around it. */
    private void place(Kind k, double x, double y, double z, double s, double[] dir, double spin, double[] c, double open, double sun) {
        if ((k.copies + 1) * COPY > k.copy.length) k.copy = java.util.Arrays.copyOf(k.copy, k.copy.length * 2);
        double ax = dir[2], az = -dir[0], w = 1 + dir[1]; if (w < 1e-4) { ax = 1; az = 0; w = 0; }
        double l = Math.sqrt(ax * ax + az * az + w * w); ax /= l; az /= l; w /= l; double sy = Math.sin(spin / 2), cw = Math.cos(spin / 2);
        // tilt times spin
        double qx = ax * cw - az * sy, qy = w * sy, qz = az * cw + ax * sy, qw = w * cw;
        float[] f = k.copy; int o = k.copies++ * COPY;
        f[o] = (float) x; f[o + 1] = (float) y; f[o + 2] = (float) z; f[o + 3] = (float) s; f[o + 4] = (float) qx; f[o + 5] = (float) qy; f[o + 6] = (float) qz; f[o + 7] = (float) qw;
        f[o + 8] = (float) c[0]; f[o + 9] = (float) c[1]; f[o + 10] = (float) c[2]; f[o + 11] = r.nextFloat(); f[o + 12] = (float) open; f[o + 13] = (float) sun; f[o + 14] = (float) k.sway; f[o + 15] = k.surface;
    }

    // ---- shapes, about one unit large, rooted at the origin, growing along y. Free values: how far it bends, how close to a growing tip

    private Mesh staghorn(int arms) {
        Mesh m = new Mesh();
        for (int i = 0; i < arms; i++) { double a = (i + 0.6 * r.nextDouble()) * 6.283 / arms, out = 0.35 + 0.5 * r.nextDouble(); branch(m, 0.05 * Math.cos(a), -0.05, 0.05 * Math.sin(a), Ground.unit(Math.cos(a) * out, 0.9, Math.sin(a) * out), 0.34 + 0.16 * r.nextDouble(), 0.062, 0); }
        return m;
    }

    private void branch(Mesh m, double x, double y, double z, double[] d, double len, double rad, int level) {
        int n = 3; double[][] line = new double[n][]; double[] rr = new double[n], sh = new double[n], e = new double[n], f = new double[n]; double bx = r.nextGaussian() * 0.12, bz = r.nextGaussian() * 0.12;
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0); line[i] = new double[] { x + (d[0] + bx * u) * len * u, y + (d[1] + 0.12 * u) * len * u, z + (d[2] + bz * u) * len * u }; rr[i] = rad * (1 - 0.38 * u); sh[i] = Math.min(1, 0.35 + 0.75 * line[i][1]); f[i] = level == 2 ? u * u : level == 1 ? u * u * 0.3 : 0; }
        if (coarse) m.tube(new double[][] { line[0], line[2] }, new double[] { rr[0], rr[2] }, 3, WHITE, new double[] { sh[0], sh[2] }, e, new double[] { f[0], f[2] }); else m.tube(line, rr, 5, WHITE, sh, e, f);
        if (level == 2) return;
        for (int i = 0, k = 2 + r.nextInt(2); i < k; i++) {
            double[] p = line[i == 0 ? n - 1 : 1 + r.nextInt(n - 2)]; double a = r.nextDouble() * 6.283, s = i == 0 ? 0.3 : 0.75;
            branch(m, p[0], p[1], p[2], Ground.unit(d[0] + Math.cos(a) * s, d[1] + 0.25, d[2] + Math.sin(a) * s), len * (0.62 + 0.2 * r.nextDouble()), rad * 0.66, level + 1);
        }
    }

    private Mesh table() {
        Mesh m = new Mesh(); double[] sh = { 0.3, 0.3, 0.4 }, no = { 0, 0, 0 };
        m.tube(new double[][] { { 0, -0.1, 0 }, { 0.02, 0.15, 0 }, { 0, 0.34, 0.02 } }, new double[] { 0.16, 0.10, 0.22 }, 9, WHITE, sh, no, no);
        int rings = coarse ? 4 : 7, seg = coarse ? 16 : 36; double p1 = r.nextDouble() * 6, p2 = r.nextDouble() * 6;
        for (int side = 0; side < 2; side++) {
            int first = m.points;
            for (int i = 0; i < rings; i++) for (int s = 0; s <= seg; s++) {
                double u = i / (rings - 1.0), a = s * 2 * Math.PI / seg, rim = 0.85 + 0.10 * Math.sin(3 * a + p1) + 0.07 * Math.sin(7 * a + p2), rad = u * rim;
                m.point(Math.cos(a) * rad, 0.36 + 0.10 * u * u + 0.02 * Math.sin(5 * a + 6 * u) - side * 0.035 * (1.2 - u), Math.sin(a) * rad, 0, 1, 0, 1, 1, 1, side == 0 ? 0.75 + 0.25 * u : 0.25, 0, side == 0 ? Math.pow(u, 6) : 0);
            }
            int at = m.indices; m.grid(first, rings, seg + 1); m.normals(first);
            for (int i = first; i < m.points; i++) { int o = i * Mesh.STRIDE; if (m.v[o + 4] < 0 == (side == 0)) for (int q = 3; q < 6; q++) m.v[o + q] = -m.v[o + q]; }
            assert at < m.indices;
        }
        for (int i = 0; i < 90; i++) {
            double a = r.nextDouble() * 6.283, u = Math.sqrt(r.nextDouble()) * 0.84, x = Math.cos(a) * u, z = Math.sin(a) * u, y = 0.36 + 0.10 * u * u, h = 0.05 + 0.05 * r.nextDouble(); if (coarse) continue;
            m.tube(new double[][] { { x, y - 0.01, z }, { x + 0.25 * h * Math.cos(a), y + h, z + 0.25 * h * Math.sin(a) } }, new double[] { 0.024, 0.014 }, 4, WHITE, new double[] { 0.6, 1 }, no, new double[] { 0, 0.9 });
        }
        return m;
    }

    private Mesh boulder(double rough) {
        Mesh m = new Mesh(); int rows = coarse ? 7 : 16, cols = coarse ? 12 : 26; Noise n = new Noise(r.nextLong());
        for (int i = 0; i < rows; i++) for (int s = 0; s < cols; s++) {
            double b = i * Math.PI / (rows - 1) * 0.86, a = (s % (cols - 1)) * 2 * Math.PI / (cols - 1), x = Math.sin(b) * Math.cos(a), y = Math.cos(b), z = Math.sin(b) * Math.sin(a), k = 1 + rough * 1.6 * n.layers(x * 1.4, y * 1.4, z * 1.4, 2);
            m.point(x * k, y * k * 0.78 + 0.1, z * k, x, y, z, 1, 1, 1, Math.min(1, 0.45 + 0.6 * y), 0, 0.15);
        }
        m.grid(0, rows, cols); return m;
    }

    private Mesh tubes() {
        Mesh m = new Mesh(); int many = 4 + r.nextInt(4);
        for (int i = 0; i < many; i++) {
            double a = i * 6.283 / many + r.nextDouble(), out = i == 0 ? 0 : 0.16 + 0.12 * r.nextDouble(), h = 0.45 + 0.65 * r.nextDouble(), w = 0.085 + 0.05 * r.nextDouble(), lx = Math.cos(a) * 0.25, lz = Math.sin(a) * 0.25;
            int first = m.points, seg = coarse ? 6 : 12; double[][] prof = { { 0, 0.75 }, { 0.3, 0.9 }, { 0.65, 1.05 }, { 0.93, 1.1 }, { 1, 1.0 }, { 0.985, 0.82 }, { 0.8, 0.72 }, { 0.45, 0.6 } };
            for (int p = 0; p < prof.length; p++) for (int s = 0; s <= seg; s++) {
                double g = s * 2 * Math.PI / seg, u = prof[p][0], rad = w * prof[p][1]; boolean in = p > 5;
                m.point(Math.cos(a) * out + lx * u * u * h + Math.cos(g) * rad, u * h - 0.04, Math.sin(a) * out + lz * u * u * h + Math.sin(g) * rad, p == 4 ? 0 : in ? -Math.cos(g) : Math.cos(g), p == 4 ? 1 : 0.1, p == 4 ? 0 : in ? -Math.sin(g) : Math.sin(g), 1, 1, 1, in ? 0.16 - 0.06 * (p - 6) : 0.5 + 0.5 * u, u * u * 0.5, p == 4 ? 1 : 0);
            }
            m.grid(first, prof.length, seg + 1);
        }
        return m;
    }

    private Mesh fan() { Mesh m = new Mesh(); twig(m, 0, -0.03, 1.57, 0.2, 0.030, 0); return m; }

    /** A sea fan branches in one plane only. Its twigs are flat strips. */
    private void twig(Mesh m, double x, double y, double a, double len, double w, int level) {
        double nx = x + Math.cos(a) * len, ny = y + Math.sin(a) * len, w2 = w * 0.8; int f = m.points; if (coarse) w *= 1.25;
        double bow = 0.10 * Math.sin(x * 2.2), bow2 = 0.10 * Math.sin(nx * 2.2), px = -Math.sin(a), py = Math.cos(a), b0 = y * y * 0.35, b1 = ny * ny * 0.35, s0 = 0.55 + 0.45 * Math.min(1, y), s1 = 0.55 + 0.45 * Math.min(1, ny);
        if (!coarse || level < 7) {
        m.point(x - px * w, y - py * w, bow, -px * 0.6, -py * 0.6, 0.8, 1, 1, 1, s0, b0, level / 9.0); m.point(x + px * w, y + py * w, bow, px * 0.6, py * 0.6, 0.8, 1, 1, 1, s0, b0, level / 9.0);
        m.point(nx + px * w2, ny + py * w2, bow2, px * 0.6, py * 0.6, 0.8, 1, 1, 1, s1, b1, level / 9.0); m.point(nx - px * w2, ny - py * w2, bow2, -px * 0.6, -py * 0.6, 0.8, 1, 1, 1, s1, b1, level / 9.0);
        m.quad(f, f + 1, f + 2, f + 3); }
        if (coarse) { w /= 1.25; w2 = w * 0.8; }
        if (level >= 8 || Math.abs(nx) > 0.75 && r.nextInt(3) == 0) return;
        double open = 0.30 + 0.2 * r.nextDouble(), next = len * (level < 3 ? 0.86 : 0.9) * (0.85 + 0.3 * r.nextDouble()), home = (1.57 - a) * 0.06;
        twig(m, nx, ny, a + open + home, next, w2 * 0.92, level + 1); twig(m, nx, ny, a - open * (0.7 + 0.5 * r.nextDouble()) + home, next, w2 * 0.92, level + 1);
    }

    private Mesh cabbage() {
        Mesh m = new Mesh(); int leaves = 4 + r.nextInt(3);
        for (int l = 0; l < leaves; l++) {
            int rows = coarse ? 4 : 7, cols = coarse ? 10 : 22, first = m.points; double turn = l * 2.4 + r.nextDouble(), size = 0.45 + 0.4 * r.nextDouble(), lift = 0.25 + 0.5 * r.nextDouble(), ph = r.nextDouble() * 6;
            for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
                double u = i / (rows - 1.0), a = turn + (c / (cols - 1.0) - 0.5) * 3.6, rad = size * (0.10 + 0.9 * u) * (1 + 0.08 * Math.sin(5 * a + ph));
                m.point(Math.cos(a) * rad, size * lift * (1.6 * Math.pow(u, 1.5)) + 0.05 * u * u * Math.sin(7 * a + ph) + l * 0.03 - 0.05, Math.sin(a) * rad, 0, 1, 0, 1, 1, 1, 0.3 + 0.7 * u, 0, Math.pow(u, 9));
            }
            m.grid(first, rows, cols); m.normals(first);
        }
        return m;
    }

    private Mesh fingers() {
        Mesh m = new Mesh();
        for (int i = 0; i < 26; i++) {
            double a = r.nextDouble() * 6.283, out = Math.sqrt(r.nextDouble()), h = (0.75 - 0.35 * out) * (0.7 + 0.5 * r.nextDouble()), lx = Math.cos(a) * out, lz = Math.sin(a) * out;
            strand(m, lx * 0.22, lz * 0.22, lx * 0.45, lz * 0.45, h, 0.05 + 0.02 * r.nextDouble(), 0.8, 5, 6, 0.5);
        }
        return m;
    }

    private Mesh anemone() {
        Mesh m = new Mesh(); double[] no = { 0, 0, 0 };
        m.tube(new double[][] { { 0, -0.1, 0 }, { 0, 0.12, 0 }, { 0, 0.24, 0 } }, new double[] { 0.42, 0.40, 0.62 }, 16, new double[] { 0.8, 0.5, 0.5 }, new double[] { 0.3, 0.35, 0.3 }, no, no);
        for (int i = 0; i < 150; i++) {
            double out = Math.sqrt((i + 0.5) / 150), a = i * 2.39996, lx = Math.cos(a) * out, lz = Math.sin(a) * out;
            strand(m, lx * 0.58, lz * 0.58, lx * 0.62, lz * 0.62, 0.52 + 0.2 * r.nextDouble() - 0.15 * out, 0.030, 1.15, 6, 5, 1);
            for (int k = 0; k < (coarse ? 3 * 4 + 1 : 6 * 6 + 1); k++) m.v[(m.points - 1 - k) * Mesh.STRIDE + 1] += 0.2f;
        }
        return m;
    }

    /** One finger or tentacle. end: how thick its tip is compared to its foot. */
    private void strand(Mesh m, double x, double z, double leanX, double leanZ, double h, double w, double end, int n, int sides, double bend) {
        double[][] line = new double[n][]; double[] rr = new double[n], sh = new double[n], e = new double[n], f = new double[n]; double cx = r.nextGaussian() * 0.06, cz = r.nextGaussian() * 0.06;
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0); line[i] = new double[] { x + leanX * u * u * 0.9 + cx * Math.sin(u * 4), h * (u - 0.12 * u * u), z + leanZ * u * u * 0.9 + cz * Math.sin(u * 4) }; rr[i] = w * (1 + (end - 1) * u); sh[i] = 0.25 + 0.75 * u; e[i] = bend * u * u * h; f[i] = Math.pow(u, 5); }
        if (coarse && n > 4) { int k = n / 2, l = n - 1; m.tube(new double[][] { line[0], line[k], line[l] }, new double[] { rr[0], rr[k], rr[l] }, 3, WHITE, new double[] { sh[0], sh[k], sh[l] }, new double[] { e[0], e[k], e[l] }, new double[] { f[0], f[k], f[l] }); }
        else m.tube(line, rr, sides, WHITE, sh, e, f);
    }

    private Mesh grass() {
        Mesh m = new Mesh();
        for (int b = 0; b < 13; b++) {
            double a = r.nextDouble() * 6.283, px = r.nextGaussian() * 0.16, pz = r.nextGaussian() * 0.16, h = 0.6 + 0.8 * r.nextDouble(), lean = 0.1 + 0.35 * r.nextDouble(), w = 0.018 + 0.010 * r.nextDouble(); int first = m.points, n = coarse ? 4 : 7;
            for (int i = 0; i < n; i++) {
                double u = i / (n - 1.0), x = px + Math.sin(a) * lean * u * u, z = pz + Math.cos(a) * lean * u * u, ww = w * (1 - Math.pow(u, 4)) + 0.002;
                for (int s = -1; s <= 1; s += 2) m.point(x + Math.cos(a) * ww * s, h * u, z - Math.sin(a) * ww * s, Math.sin(a) + Math.cos(a) * 0.4 * s, 0.25, Math.cos(a) - Math.sin(a) * 0.4 * s, 1, 1, 1, 0.25 + 0.75 * u, u * u * h, u);
            }
            m.grid(first, n, 2);
        }
        return m;
    }

    /** Long weed with leaves, almost up to the surface. */
    private Mesh kelp() {
        Mesh m = new Mesh(); int n = 16; double H = 4.6; double[][] line = new double[n][]; double[] rr = new double[n], sh = new double[n], e = new double[n], f = new double[n];
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0); line[i] = new double[] { 0.12 * Math.sin(u * 7), u * H, 0.12 * Math.cos(u * 6) }; rr[i] = 0.016 * (1.3 - u); sh[i] = 0.4 + 0.6 * u; e[i] = u * u * 1.6; f[i] = 0.1; }
        m.tube(line, rr, 5, WHITE, sh, e, f);
        for (int l = 0; l < 44; l++) {
            double u = 0.08 + 0.92 * l / 43.0, a = l * 2.4, len = 0.55 * (1 - 0.45 * u) * (0.7 + 0.5 * r.nextDouble()), bx = 0.12 * Math.sin(u * 7), by = u * H, bz = 0.12 * Math.cos(u * 6); int first = m.points, k = coarse ? 3 : 6;
            for (int i = 0; i < k; i++) {
                double q = i / (k - 1.0), ww = 0.055 * Math.sin(Math.PI * Math.min(1, 0.08 + q * 0.95)) + 0.003, x = bx + Math.cos(a) * len * q, z = bz + Math.sin(a) * len * q, y = by + len * (0.55 * q - 0.55 * q * q) + 0.015 * Math.sin(q * 14);
                for (int s = -1; s <= 1; s += 2) m.point(x - Math.sin(a) * ww * s, y, z + Math.cos(a) * ww * s, 0.3 * s * -Math.sin(a), 1, 0.3 * s * Math.cos(a), 1, 1, 1, 0.45 + 0.55 * u, u * u * 1.6 + 0.12 * q, 0.3 + 0.7 * q);
            }
            m.grid(first, k, 2);
        }
        return m;
    }

    private Mesh urchin() {
        Mesh m = new Mesh(); double[] no = { 0, 0 };
        for (int i = 0; i < 110; i++) {
            double y = 1 - 1.5 * (i + 0.5) / 110, q = Math.sqrt(1 - y * y), a = i * 2.39996, x = Math.cos(a) * q, z = Math.sin(a) * q, l = 1.0 + 0.5 * r.nextDouble();
            m.tube(new double[][] { { x * 0.3, y * 0.3 + 0.2, z * 0.3 }, { x * l, y * l + 0.2, z * l } }, new double[] { 0.035, 0.008 }, 4, WHITE, new double[] { 0.3, 1 }, no, new double[] { 0, 0.5 });
        }
        return m;
    }

    private Mesh starfish() {
        Mesh m = new Mesh(); int rows = coarse ? 3 : 7, cols = coarse ? 21 : 61;
        for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
            double u = i / (rows - 1.0), a = (c % (cols - 1)) * 2 * Math.PI / (cols - 1), arm = Math.pow(0.5 + 0.5 * Math.cos(5 * a), 1.6), rad = u * (0.28 + 0.72 * arm), h = 0.17 * Math.sqrt(Math.max(0, 1 - u * u)) * (1 - 0.45 * u);
            m.point(Math.cos(a) * rad, h, Math.sin(a) * rad, 0, 1, 0, 1, 1, 1, 0.7 + 0.3 * (1 - u), 0, 0);
        }
        m.grid(0, rows, cols); m.normals(0);
        for (int i = 0; i < m.points; i++) { int o = i * Mesh.STRIDE; if (m.v[o + 4] < 0) for (int q = 3; q < 6; q++) m.v[o + q] = -m.v[o + q]; }
        return m;
    }

    /** A giant clam: two wavy shells, bright flesh between them. */
    private Mesh clam() {
        Mesh m = new Mesh();
        for (int side = -1; side <= 1; side += 2) for (int part = 0; part < 2; part++) {
            int rows = coarse ? 5 : 9, cols = coarse ? 21 : 41, first = m.points;
            for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
                double u = i / (rows - 1.0), q = c / (cols - 1.0) * 2 - 1, wave = Math.sin(q * 15) * 0.10 * u, x = q * (0.55 + 0.45 * u) * Math.sqrt(Math.max(0.02, 1 - 0.25 * q * q)), open = part == 0 ? 0.36 * Math.sin(u * 2.4) + wave * 0.9 : (0.05 + 0.26 * u) + wave;
                double y = part == 0 ? 0.72 * u * Math.sqrt(Math.max(0, 1 - 0.55 * q * q)) : 0.72 * Math.sqrt(Math.max(0, 1 - 0.55 * q * q)) * (0.86 + 0.10 * u) + 0.02 * Math.sin(q * 30 + u * 9);
                m.point(x, y - 0.05, side * open, 0, 0, 1, 1, 1, 1, part == 0 ? 0.35 + 0.5 * u : 0.5 + 0.5 * u, 0, part);
            }
            m.grid(first, rows, cols); m.normals(first);
            for (int i = first; i < m.points; i++) { int o = i * Mesh.STRIDE; double want = part == 0 ? m.v[o + 5] * side : m.v[o + 4]; if (want < 0) for (int q = 3; q < 6; q++) m.v[o + q] = -m.v[o + q]; }
        }
        return m;
    }
}
