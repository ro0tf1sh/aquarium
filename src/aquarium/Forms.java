package aquarium;

/** The shapes of everything that moves and is not a fish. */
final class Forms {
    private static final double[] WHITE = { 1, 1, 1 };
    private static double[] fill(int n, double v) { double[] a = new double[n]; java.util.Arrays.fill(a, v); return a; }

    /** A jellyfish one unit wide at rest. Colour holds: how far from the crown, angle, part (0 bell, 1 thread, 2 arm), chance. */
    static Mesh medusa(boolean arms) {
        Mesh m = new Mesh(); int rows = 20, cols = 49;
        for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) { double u = i / (rows - 1.0), a = c * 2 * Math.PI / (cols - 1); m.point(Math.cos(a), 0, Math.sin(a), 0, 1, 0, u, a, 0, 0, u, a); }
        m.grid(0, rows, cols); java.util.Random r = new java.util.Random(5); int many = arms ? 16 : 54;
        for (int t = 0; t < many; t++) {
            double a = (t + 0.5 * r.nextDouble()) * 2 * Math.PI / many, len = (arms ? 2.6 : 0.9) * (0.55 + 0.9 * r.nextDouble()); int first = m.points, n = 16; double ch = r.nextDouble();
            for (int i = 0; i < n; i++) for (int s = -1; s <= 1; s += 2) { double u = i / (n - 1.0); m.point(Math.cos(a), -u * len, Math.sin(a), s, 0, 0, u, a, 1, ch, u, s); }
            m.grid(first, n, 2);
        }
        for (int t = 0; t < 4; t++) {
            double a = t * Math.PI / 2 + 0.4, len = arms ? 2.5 : 0.85; int first = m.points, n = 30; double ch = r.nextDouble();
            for (int i = 0; i < n; i++) for (int s = 0; s < 5; s++) { double u = i / (n - 1.0); m.point(Math.cos(a), -u * len, Math.sin(a), s / 2.0 - 1, 0, 0, u, a, 2, ch, u, s / 2.0 - 1); }
            m.grid(first, n, 5);
        }
        return m;
    }

    /** A sea turtle, one unit long from beak to tail. Colour holds: along, height, part (0 shell, 1 head and tail, 2 front flipper, 3 hind flipper), side. */
    static Mesh turtle() {
        Mesh m = new Mesh(); int rows = 21, cols = 33;
        for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
            double b = i * Math.PI / (rows - 1), a = c * 2 * Math.PI / (cols - 1), cx = Math.cos(b), ring = Math.sin(b), y = Math.sin(a) * ring, z = Math.cos(a) * ring, heart = 1 - 0.20 * Math.max(0, -cx);
            double px = 0.03 + cx * 0.37, pz = z * 0.30 * heart, py = y > 0 ? Math.pow(y, 0.85) * 0.155 : y * 0.055; double[] n = Ground.unit(cx * 0.35, y > 0 ? y * 0.95 + 0.03 : y * 1.6, z * 0.5);
            m.point(px, py, pz, n[0], n[1], n[2], 0.45 - px, py, 0, 0, px * 1.9, pz * 1.9);
        }
        m.grid(0, rows, cols);
        ball(m, new double[][] { { 0.36, 0.005, 0.055, 0.05 }, { 0.42, 0.02, 0.062, 0.056 }, { 0.48, 0.037, 0.066, 0.062 }, { 0.535, 0.036, 0.058, 0.056 }, { 0.575, 0.024, 0.032, 0.036 }, { 0.595, 0.010, 0.006, 0.010 } });
        ball(m, new double[][] { { -0.30, -0.005, 0.03, 0.018 }, { -0.36, -0.01, 0.018, 0.012 }, { -0.42, -0.012, 0.003, 0.003 } });
        for (int s = -1; s <= 1; s += 2) { flipper(m, 0.27, 0.02, 0.20 * s, 0.50, 0.95, 0.105, 2, s); flipper(m, -0.24, -0.005, 0.16 * s, 0.23, 2.35, 0.075, 3, s); }
        return m;
    }

    private static void ball(Mesh m, double[][] ring) {
        int first = m.points, cols = 15;
        for (int i = 0; i < ring.length; i++) for (int c = 0; c < cols; c++) { double a = c * 2 * Math.PI / (cols - 1), y = ring[i][1] + Math.sin(a) * ring[i][3], z = Math.cos(a) * ring[i][2]; double[] n = Ground.unit(i > ring.length - 3 ? 0.6 * Math.signum(ring[i][0]) : 0, Math.sin(a), Math.cos(a)); m.point(ring[i][0], y, z, n[0], n[1], n[2], 0.45 + ring[i][0] , y, 1, 0, a, i * 0.4); }
        m.grid(first, ring.length, cols);
    }

    private static void flipper(Mesh m, double x, double y, double z, double len, double angle, double wide, int part, int side) {
        int first = m.points, rows = 11, cols = 7;
        for (int face = 0; face < 2; face++) for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
            double w = i / (rows - 1.0), q = 2.0 * c / (cols - 1) - 1, a = angle + 0.75 * w * w, prof = (0.55 + 0.55 * Math.sin(Math.min(1, w * 1.15) * 2.4)) * Math.sqrt(Math.max(0.02, 1 - Math.pow(w, 5)));
            double cx = x + Math.cos(a) * len * w, cz = z + side * Math.sin(a) * len * w, px = cx + Math.sin(a) * q * wide * prof, pz = cz - side * Math.cos(a) * q * wide * prof, h = (1 - q * q) * 0.016 * (1 - 0.7 * w) * (face == 0 ? 1 : -1);
            m.point(px, y + h, pz, 0.1 * q, face == 0 ? 1 : -1, 0, 0.45 - px, y, part, side, q * 1.5 + 4 * part, w);
        }
        m.grid(first, rows, cols); m.grid(first + rows * cols, rows, cols);
    }

    /** A record, radius one, thin. */
    static Mesh record() {
        Mesh m = new Mesh(); int rings = 22, cols = 65;
        for (int i = 0; i < rings; i++) for (int c = 0; c < cols; c++) { double d = i / (rings - 1.0), a = c * 2 * Math.PI / (cols - 1); m.point(Math.cos(a) * d, 0, Math.sin(a) * d, 0, 1, 0, 0, 0, 0, 0, Math.cos(a) * d, Math.sin(a) * d); }
        m.grid(0, rings, cols); int n = 14, first = m.points;
        for (int i = 0; i < n; i++) for (int s = -1; s <= 1; s += 2) { double u = i / (n - 1.0); m.point(-0.96 - u * 1.3, 0, s * 0.016 * (1 - u), 0, 1, 0, 0, 0, 0, 0, 0.98, 0.1); }
        m.grid(first, n, 2); return m;
    }

    /** The crab, one unit wide without its legs. Parts: 0 body, 2 leg, 3 claw, 4 eye. */
    static Mesh crab() {
        Mesh m = new Mesh(); int rows = 15, cols = 27;
        for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) {
            double b = i * Math.PI / (rows - 1), a = c * 2 * Math.PI / (cols - 1), y = Math.cos(b), q = Math.sin(b), x = Math.cos(a) * q, z = Math.sin(a) * q, k = 1 + 0.03 * Math.cos(a * 11) * q;
            m.point(x * 0.33 * k + 0.02, 0.27 + (y > 0 ? y * 0.15 : y * 0.10), z * (0.50 + 0.06 * x) * k, x * 0.6, y, z * 0.5, 0, 0, 0, 0, x, z);
        }
        m.grid(0, rows, cols);
        for (int s = -1; s <= 1; s += 2) {
            for (int l = 0; l < 4; l++) {
                double x0 = 0.16 - l * 0.13, out = 0.30 - Math.abs(l - 1.5) * 0.05, fan = (1.2 - l) * 0.16;
                limb(m, new double[][] { { x0, 0.24, s * 0.40 }, { x0 + fan * 0.5, 0.42, s * (0.52 + out * 0.45) }, { x0 + fan, 0.30, s * (0.56 + out) }, { x0 + fan * 1.3, 0.01, s * (0.66 + out * 1.1) } }, new double[] { 0.050, 0.046, 0.034, 0.010 }, 2, l + (s > 0 ? 0 : 4) * 1.4, s);
            }
            limb(m, new double[][] { { 0.24, 0.24, s * 0.34 }, { 0.38, 0.30, s * 0.50 }, { 0.52, 0.30, s * 0.44 } }, new double[] { 0.055, 0.065, 0.07 }, 3, 0, s);
            limb(m, new double[][] { { 0.50, 0.30, s * 0.45 }, { 0.60, 0.33, s * 0.40 }, { 0.72, 0.33, s * 0.31 }, { 0.82, 0.30, s * 0.22 } }, new double[] { 0.08, 0.125, 0.085, 0.012 }, 3, 0, s);
            limb(m, new double[][] { { 0.62, 0.25, s * 0.36 }, { 0.72, 0.23, s * 0.24 }, { 0.80, 0.25, s * 0.18 } }, new double[] { 0.055, 0.045, 0.010 }, 3, 0, s);
            limb(m, new double[][] { { 0.28, 0.33, s * 0.12 }, { 0.33, 0.44, s * 0.135 } }, new double[] { 0.018, 0.018 }, 1, 0, s);
            limb(m, new double[][] { { 0.33, 0.43, s * 0.135 }, { 0.335, 0.49, s * 0.137 } }, new double[] { 0.034, 0.030 }, 4, 0, s);
        }
        return m;
    }

    private static void limb(Mesh m, double[][] line, double[] r, int part, double number, int side) {
        int first = m.points, n = line.length; double[] w = new double[n]; for (int i = 0; i < n; i++) w[i] = part == 3 ? Math.max(0, line[i][0] - 0.24) : i / (n - 1.0);
        m.tube(line, r, 8, WHITE, fill(n, side), fill(n, number), w); for (int i = first; i < m.points; i++) { m.v[i * Mesh.STRIDE + 6] = 0; m.v[i * Mesh.STRIDE + 7] = 0; m.v[i * Mesh.STRIDE + 8] = part; }
    }

    /** An eel, standing up, one unit high, its head bent forward. */
    static Mesh eel() {
        Mesh m = new Mesh(); int n = 13; double[][] line = new double[n][]; double[] r = new double[n];
        for (int i = 0; i < n; i++) { double u = i / (n - 1.0), h = Math.max(0, u - 0.78) / 0.22; line[i] = new double[] { 0.15 * h * h + 0.03 * h, u * 0.95 + 0.06 * Math.sin(h * 2.6), 0 }; r[i] = 0.026 + 0.010 * Math.sin(h * 2.6); }
        m.tube(line, r, 8, WHITE, fill(n, 0), fill(n, 0), fill(n, 0));
        for (int i = 0; i < m.points; i++) { int o = i * Mesh.STRIDE; m.v[o + 6] = m.v[o + 1]; m.v[o + 7] = m.v[o + 2]; m.v[o + 8] = 0; m.v[o + 10] = (i % 9) / 4f; }
        for (int s = -1; s <= 1; s += 2) { int first = m.points; for (int i = 0; i < 4; i++) for (int c = 0; c < 9; c++) { double w = i / 3.0, a = c * Math.PI / 4; m.point(0.10 + Math.cos(a) * w * 0.014, 0.985 + Math.sin(a) * w * 0.014, s * (0.036 - 0.004 * w), 0, 0, s, 0, 0, Breed.EYE, s, Math.cos(a) * w, Math.sin(a) * w); } m.grid(first, 4, 9); }
        return m;
    }

    // ---- finds from another era. Shade holds the number of the side: 0 front, 1 back, 2 to 5 edges, 6 plain, 7 screen, 8 metal, 9 glass

    private static void part(Mesh m, double x, double y, double z, double w, double h, double d, double r, double g, double b) {
        int first = m.points; m.box(w, h, d); for (int i = first; i < m.points; i++) { int o = i * Mesh.STRIDE; m.v[o] += (float) x; m.v[o + 1] += (float) y; m.v[o + 2] += (float) z; m.v[o + 6] = (float) r; m.v[o + 7] = (float) g; m.v[o + 8] = (float) b; m.v[o + 9] = 6; }
    }

    static Mesh slab(double w, double h, double d) { Mesh m = new Mesh(); m.box(w, h, d); return m; }

    static Mesh television() {
        Mesh m = new Mesh(); m.box(1.25, 0.95, 0.5); part(m, 0, 0.02, -0.38, 0.95, 0.72, 0.34, 0.05, 0.04, 0.03); part(m, -0.42, -0.52, 0.02, 0.10, 0.14, 0.3, 0.03, 0.025, 0.02); part(m, 0.42, -0.52, 0.02, 0.10, 0.14, 0.3, 0.03, 0.025, 0.02);
        int first = m.points, rows = 11, cols = 15;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) { double u = c / (cols - 1.0), v = r / (rows - 1.0), x = 2 * u - 1, y = 1 - 2 * v, bulge = 0.055 * (1 - x * x * 0.6) * (1 - y * y * 0.6); double[] n = Ground.unit(x * 0.18, y * 0.16, 1); m.point(-0.135 + x * 0.425, 0.01 + y * 0.375, 0.235 + bulge, n[0], n[1], n[2], 1, 1, 1, 7, u, v); }
        m.grid(first, rows, cols);
        for (int k = 0; k < 3; k++) { int n = 2; m.tube(new double[][] { { 0.455, 0.30 - k * 0.19, 0.24 }, { 0.455, 0.30 - k * 0.19, 0.30 } }, new double[] { 0.065, 0.055 }, 14, new double[] { 0.20, 0.18, 0.14 }, fill(n, 6), fill(n, 0), fill(n, 0)); }
        for (int s = -1; s <= 1; s += 2) m.tube(new double[][] { { 0.02 * s, 0.46, -0.05 }, { 0.20 * s, 0.75, -0.06 }, { 0.40 * s, 1.05, -0.05 } }, new double[] { 0.012, 0.008, 0.006 }, 6, new double[] { 0.6, 0.62, 0.65 }, fill(3, 8), fill(3, 0), fill(3, 0));
        return m;
    }

    static Mesh tapehead() {
        Mesh m = new Mesh(); part(m, 0, -0.18, 0, 1, 0.5, 0.7, 0.20, 0.21, 0.23); int first = m.points, rows = 17, cols = 2;
        for (int i = 0; i < rows; i++) for (int c = 0; c < cols; c++) { double a = Math.PI * i / (rows - 1); m.point(-Math.cos(a) * 0.40, 0.06 + Math.sin(a) * 0.42, (c * 2 - 1) * 0.30, -Math.cos(a), Math.sin(a), 0, 1, 1, 1, 8, i / (rows - 1.0), c); }
        m.grid(first, rows, cols);
        for (int s = -1; s <= 1; s += 2) { int mid = m.point(0, 0.06, s * 0.30, 0, 0, s, 1, 1, 1, 8, 0.2, 0.2); for (int i = 0; i < rows; i++) { double a = Math.PI * i / (rows - 1); m.point(-Math.cos(a) * 0.40, 0.06 + Math.sin(a) * 0.42, s * 0.30, 0, 0, s, 1, 1, 1, 8, 0.2, 0.2); } for (int i = 0; i < rows - 1; i++) m.tri(mid, mid + 1 + i, mid + 2 + i); }
        part(m, 0, 0.28, 0, 0.012, 0.41, 0.605, 0.01, 0.01, 0.01); for (int k = -1; k <= 1; k++) part(m, k * 0.27, -0.50, 0, 0.05, 0.2, 0.05, 0.72, 0.48, 0.14);
        return m;
    }

    /** A bottle lying along x, its neck forward. The note and the cork are solid, the glass comes last. */
    static Mesh bottleInside() { Mesh m = new Mesh(); m.tube(new double[][] { { -0.38, -0.03, 0 }, { 0.10, -0.03, 0 } }, new double[] { 0.075, 0.075 }, 14, new double[] { 0.80, 0.70, 0.48 }, fill(2, 6), fill(2, 0), fill(2, 0)); m.tube(new double[][] { { 0.50, 0, 0 }, { 0.60, 0, 0 } }, new double[] { 0.052, 0.060 }, 12, new double[] { 0.42, 0.24, 0.10 }, fill(2, 6), fill(2, 0), fill(2, 0)); return m; }
    static Mesh bottle() {
        Mesh m = new Mesh(); double[][] p = { { -0.47, 0.01 }, { -0.50, 0.09 }, { -0.49, 0.15 }, { -0.45, 0.17 }, { -0.2, 0.172 }, { 0.12, 0.17 }, { 0.22, 0.14 }, { 0.29, 0.085 }, { 0.36, 0.06 }, { 0.50, 0.056 }, { 0.51, 0.070 }, { 0.545, 0.070 }, { 0.55, 0.055 } }; int cols = 25;
        for (int i = 0; i < p.length; i++) for (int c = 0; c < cols; c++) { double a = c * 2 * Math.PI / (cols - 1); double[] q = p[Math.min(p.length - 1, i + 1)], o = p[Math.max(0, i - 1)], n = Ground.unit(-(q[1] - o[1]), (q[0] - o[0]) * Math.cos(a), (q[0] - o[0]) * Math.sin(a)); m.point(p[i][0], Math.cos(a) * p[i][1], Math.sin(a) * p[i][1], n[0], n[1], n[2], 0.25, 0.75, 0.55, 9, 0, 0); }
        m.grid(0, p.length, cols); return m;
    }

    static Mesh card() { Mesh m = new Mesh(); for (int i = 0; i < 4; i++) { double x = i == 1 || i == 2 ? 1 : -1, y = i > 1 ? 1 : -1; m.point(x, y, 0, 0, 0, 1, 1, 1, 1, 1, x, y); } m.quad(0, 1, 2, 3); return m; }
}
