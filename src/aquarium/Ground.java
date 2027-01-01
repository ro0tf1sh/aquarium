package aquarium;

import java.util.Random;
import java.util.stream.IntStream;

/**
 * The landscape. Rock grows out of a distance field (how far is it from here to the nearest stone), which gives
 * towers, arches and overhangs; sand lies between. Every start gives another reef. Lengths are metres, y points up,
 * the eye stands near z = 0 and looks towards negative z.
 */
final class Ground {
    static final double SURFACE = 8.6;
    private static final double X0 = -36, X1 = 36, Y0 = -1.3, Y1 = 7.9, CELL = 0.18, NEAR = -3.2, GROW = 0.0012, STEP = 0.13;
    private static final int NX = (int) ((X1 - X0) / CELL), NY = (int) ((Y1 - Y0) / CELL), NZ = 118;
    /** Where the sunlight comes from, for the shadows that are worked out once. */
    static final double[] SUN = unit(0.34, 1, 0.3);

    private final float[] field = new float[NX * NY * NZ];
    private final Noise noise;
    private final double[][] blob;
    private final double[][] bar;
    private final double tilt;

    Ground(long seed) {
        noise = new Noise(seed); Random r = new Random(seed * 31 + 7); tilt = r.nextDouble() * 6;
        double m = r.nextBoolean() ? 1 : -1, j = 0.7;
        java.util.List<double[]> b = new java.util.ArrayList<>();
        // the large tower on one side
        b.add(new double[] { m * (-7.6 + j * w(r)), 1.0, -12.5 + j * w(r), 2.9, 4.6 + 0.6 * w(r), 2.6 });
        b.add(new double[] { m * (-5.4 + j * w(r)), 0.3, -10.9, 1.9, 2.3 + 0.4 * w(r), 1.6 });
        b.add(new double[] { m * (-10.6 + j * w(r)), 1.0, -14, 3.6, 5.6 + 0.6 * w(r), 3.2 });
        b.add(new double[] { m * (-8.8 + j * w(r)), 0.0, -9.2, 1.9, 1.7, 1.5 });
        // the arch on the other
        double ax = m * (5.0 + j * w(r)), bx = m * (10.4 + j * w(r));
        b.add(new double[] { ax, 0.8, -14.2, 1.35, 3.5, 1.5 });
        b.add(new double[] { bx, 1.3, -13.0, 2.7, 5.2 + 0.5 * w(r), 2.7 });
        b.add(new double[] { m * (7.6 + w(r)), 0, -10.4, 1.6, 1.25, 1.3 });
        bar = new double[][] { { ax, 3.9 + 0.3 * w(r), -14.2, bx, 4.9, -13.0, 0.95 } };
        // what lies in the open middle and behind
        b.add(new double[] { m * (0.8 + w(r)), -0.1, -20.5 + w(r), 2.6, 2.3 + 0.5 * w(r), 2.1 });
        b.add(new double[] { m * (-3.5 + w(r)), 0, -24, 4.0, 4.0 + w(r), 3 });
        b.add(new double[] { m * (1.4 + w(r)), -0.35, -11.2 + w(r), 1.0, 0.85, 0.85 });
        // the corners right in front of the glass
        b.add(new double[] { m * (-4.3 + 0.4 * w(r)), -0.35, -6.5, 1.35, 0.95, 1.0 });
        b.add(new double[] { m * (4.7 + 0.4 * w(r)), -0.35, -6.9, 1.5, 1.05, 1.1 });
        // further out, for wide screens and for the eye when it wanders
        for (int s = -1; s <= 1; s += 2) for (double x = 15.5; x < 36; x += 4.4 + 2 * r.nextDouble()) {
            b.add(new double[] { s * x, 0.7, -12 - 6 * r.nextDouble(), 2 + 1.7 * r.nextDouble(), 2.2 + 4 * r.nextDouble(), 2 + 1.5 * r.nextDouble() });
            b.add(new double[] { s * (x - 2), -0.2, -8 - 2 * r.nextDouble(), 1.3, 0.9 + 0.6 * r.nextDouble(), 1.2 });
        }
        for (double x = -34; x < 35; x += 4.6 + 2 * r.nextDouble()) b.add(new double[] { x, 0, -29 - 4 * r.nextDouble(), 3.2 + 2 * r.nextDouble(), 2.6 + 4.4 * r.nextDouble(), 2.4 });
        blob = b.toArray(new double[0][]);
        IntStream.range(0, NZ).parallel().forEach(k -> {
            double z = zAt(k);
            for (int y = 0; y < NY; y++) for (int x = 0; x < NX; x++) field[(k * NY + y) * NX + x] = (float) stone(X0 + x * CELL, Y0 + y * CELL, z);
        });
    }

    private static double w(Random r) { return r.nextDouble() * 2 - 1; }

    static double[] unit(double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); return new double[] { x / l, y / l, z / l }; }

    /** The layers lie closer together near the glass. */
    private static double zAt(double k) { return NEAR - STEP * k - GROW * k * k; }
    private static double kAt(double z) { double c = z - NEAR; return c >= 0 ? 0 : (-STEP + Math.sqrt(STEP * STEP - 4 * GROW * c)) / (2 * GROW); }

    /** Height of the sand. */
    double sand(double x, double z) {
        double far = Math.max(0, -z - 15);
        return 0.34 * noise.at(x * 0.14, 3.1, z * 0.16) + 0.10 * noise.at(x * 0.5, 7.7, z * 0.6) + 0.06 * Math.sin(x * 0.55 + z * 0.9 + tilt) - 0.045 * far;
    }

    private static double smin(double a, double b, double k) { double h = Math.max(0, k - Math.abs(a - b)) / k; return Math.min(a, b) - h * h * k * 0.25; }

    private double stone(double x, double y, double z) {
        double d = 50;
        for (double[] b : blob) {
            double px = (x - b[0]) / b[3], py = (y - b[1]) / b[4], pz = (z - b[2]) / b[5], l = Math.sqrt(px * px + py * py + pz * pz);
            double e = (l - 1) * Math.min(b[3], Math.min(b[4], b[5]));
            if (e < d + 1) d = smin(d, e, 0.9);
        }
        for (double[] b : bar) {
            double ux = b[3] - b[0], uy = b[4] - b[1], uz = b[5] - b[2], h = Math.max(0, Math.min(1, ((x - b[0]) * ux + (y - b[1]) * uy + (z - b[2]) * uz) / (ux * ux + uy * uy + uz * uz)));
            double px = x - b[0] - ux * h, py = (y - b[1] - uy * h - 0.35 * Math.sin(h * Math.PI)) * 1.25, pz = z - b[2] - uz * h;
            d = smin(d, Math.sqrt(px * px + py * py + pz * pz) - b[6], 0.9);
        }
        if (d > 1.9 || d < -2.2) return d;
        // broken surface: large lumps, ledges, holes, then grain
        double lumps = noise.layers(x * 0.55, y * 0.7, z * 0.55, 2) * 1.5, ledge = Math.abs(noise.at(x * 0.5 + 40, y * 1.7, z * 0.5)) * 0.55;
        double holes = Math.max(0, noise.at(x * 0.62 - 9, y * 0.62, z * 0.62 + 21) - 0.28) * 2.1, grain = noise.layers(x * 2.1, y * 2.1, z * 2.1, 3) * 0.42;
        return (d + lumps * 0.75 - ledge * 0.6 + 0.12 + holes + grain) * 0.75;
    }

    /** Distance to the nearest stone; negative inside. Read from the prepared field. */
    double stoneAt(double x, double y, double z) {
        double fx = clamp((x - X0) / CELL, NX - 1.001), fy = clamp((y - Y0) / CELL, NY - 1.001), fz = clamp(kAt(z), NZ - 1.001);
        int ix = (int) fx, iy = (int) fy, iz = (int) fz; fx -= ix; fy -= iy; fz -= iz; int o = (iz * NY + iy) * NX + ix, up = NX, back = NX * NY;
        double a = field[o] + (field[o + 1] - field[o]) * fx, b = field[o + up] + (field[o + up + 1] - field[o + up]) * fx,
               c = field[o + back] + (field[o + back + 1] - field[o + back]) * fx, e = field[o + back + up] + (field[o + back + up + 1] - field[o + back + up]) * fx;
        a += (b - a) * fy; c += (e - c) * fy; return a + (c - a) * fz;
    }

    private static double clamp(double v, double top) { return Math.max(0, Math.min(top, v)); }

    /** Distance to stone or sand, whichever is closer. */
    double clear(double x, double y, double z) { return Math.min(stoneAt(x, y, z), y - sand(x, z)); }

    /** The direction that leads away from stone and sand. */
    double[] away(double x, double y, double z) {
        double e = 0.2;
        return unit(clear(x + e, y, z) - clear(x - e, y, z), clear(x, y + e, z) - clear(x, y - e, z) + 1e-9, clear(x, y, z + e) - clear(x, y, z - e));
    }

    /** How much of the open water a point with this surface direction sees, 0 to 1. */
    double openness(double x, double y, double z, double[] n) {
        double sum = 0, all = 0, wgt = 1;
        for (double s : new double[] { 0.15, 0.35, 0.8, 1.7 }) { double d = clear(x + n[0] * s, y + n[1] * s, z + n[2] * s); sum += wgt * Math.max(0, Math.min(1, d / s)); all += wgt; wgt *= 0.8; }
        double v = sum / all; return 0.12 + 0.88 * v;
    }

    /** How much of the sun reaches a point, 0 to 1, with a soft edge. */
    double sun(double x, double y, double z) {
        double lit = 1, s = 0.25;
        for (int i = 0; i < 26 && y + SUN[1] * s < Y1; i++) {
            double d = stoneAt(x + SUN[0] * s, y + SUN[1] * s, z + SUN[2] * s);
            lit = Math.min(lit, 0.5 + 0.5 * d / (0.07 * s + 0.05)); if (lit <= 0) return 0;
            s += Math.max(0.12, Math.abs(d) * 0.8);
        }
        return lit * lit * (3 - 2 * lit);
    }

    /** The rock as triangles: one point in every cell the surface passes through, pulled to where it passes. */
    Mesh rock() {
        Mesh m = new Mesh(); int[] cell = new int[NX * NY * NZ]; java.util.Arrays.fill(cell, -1);
        float[][][] found = new float[NZ - 1][][];
        IntStream.range(0, NZ - 1).parallel().forEach(k -> {
            java.util.List<float[]> row = new java.util.ArrayList<>(); float[] c = new float[8];
            for (int y = 0; y < NY - 1; y++) for (int x = 0; x < NX - 1; x++) {
                int o = (k * NY + y) * NX + x, in = 0;
                for (int q = 0; q < 8; q++) { c[q] = field[o + (q & 1) + (q >> 1 & 1) * NX + (q >> 2) * NX * NY]; if (c[q] < 0) in++; }
                if (in == 0 || in == 8) continue;
                double sx = 0, sy = 0, sz = 0; int n = 0;
                for (int a = 0; a < 8; a++) for (int bit = 1; bit < 8; bit <<= 1) {
                    if ((a & bit) != 0) continue; int b = a | bit; if (c[a] < 0 == c[b] < 0) continue;
                    double f = c[a] / (c[a] - c[b]); sx += (a & 1) + (bit == 1 ? f : 0); sy += (a >> 1 & 1) + (bit == 2 ? f : 0); sz += (a >> 2) + (bit == 4 ? f : 0); n++;
                }
                double px = X0 + (x + sx / n) * CELL, py = Y0 + (y + sy / n) * CELL, pz = zAt(k + sz / n);
                if (py < sand(px, pz) - 0.5) continue;
                double e = 0.14; double[] g = unit(stoneAt(px + e, py, pz) - stoneAt(px - e, py, pz), stoneAt(px, py + e, pz) - stoneAt(px, py - e, pz) + 1e-9, stoneAt(px, py, pz + e) - stoneAt(px, py, pz - e));
                row.add(new float[] { (float) px, (float) py, (float) pz, (float) g[0], (float) g[1], (float) g[2], (float) openness(px, py, pz, g), (float) sun(px + g[0] * 0.1, py + g[1] * 0.1, pz + g[2] * 0.1), Float.intBitsToFloat(o) });
            }
            found[k] = row.toArray(new float[0][]);
        });
        for (float[][] row : found) for (float[] p : row) cell[Float.floatToRawIntBits(p[8])] = m.point(p[0], p[1], p[2], p[3], p[4], p[5], 1, 1, 1, p[6], p[7], 0);
        int[] step = { 1, NX, NX * NY };
        for (int k = 1; k < NZ - 1; k++) for (int y = 1; y < NY - 1; y++) for (int x = 1; x < NX - 1; x++) {
            int o = (k * NY + y) * NX + x; boolean in = field[o] < 0;
            for (int a = 0; a < 3; a++) {
                if (in == field[o + step[a]] < 0) continue;
                int u = step[(a + 1) % 3], w = step[(a + 2) % 3], p = cell[o], q = cell[o - u], r = cell[o - u - w], s = cell[o - w];
                if (p < 0 || q < 0 || r < 0 || s < 0) continue;
                // z runs backwards, so the order of the corners is the other way round as well
                if (in) m.quad(p, s, r, q); else m.quad(p, q, r, s);
            }
        }
        return m;
    }

    /** The sand, finer near the glass. */
    Mesh floor() {
        int cols = 300, rows = 170; Mesh m = new Mesh(); double[][][] p = new double[rows][cols][];
        IntStream.range(0, rows).parallel().forEach(r -> {
            double f = r / (rows - 1.0), z = 1 - 4 * f - 44 * f * f * f;
            for (int c = 0; c < cols; c++) {
                double u = 2.0 * c / (cols - 1) - 1, x = (10 + 34 * Math.abs(u) * (0.3 + 0.7 * f)) * u * 1.15, y = sand(x, z), e = 0.1;
                // the sand is blown up a little against the stones
                double near = Math.max(0, 1 - Math.max(0, stoneAt(x, y, z)) / 0.9); double[] n = unit(sand(x - e, z) - sand(x + e, z), 2 * e, sand(x, z - e) - sand(x, z + e));
                p[r][c] = new double[] { x, y + 0.10 * near * near, z, n[0], n[1], n[2], openness(x, y + 0.02, z, n), sun(x, y + 0.05, z) };
            }
        });
        for (double[][] row : p) for (double[] q : row) m.point(q[0], q[1], q[2], q[3], q[4], q[5], 1, 1, 1, q[6], q[7], 1);
        m.grid(0, rows, cols); return m;
    }
}
