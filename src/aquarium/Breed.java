package aquarium;

/**
 * Build plan of a fish as a body in space. Positions run from the snout (0) to the root of the tail (1); heights, widths
 * and lengths of fins are parts of the body length. The colours are painted by the shader life.frag, chosen by look.
 */
record Breed(int look, double length, double[] back, double[] belly, double[] width, Fin dorsal, Fin second, Fin anal,
             double tailLong, double tailWide, double fork, double upper, double pelvic, double pectoral, double eyeAt, double eyeUp, double eye, double supple, double scales) {

    /** A fin along the back or the belly: from, to, height, where it is highest, how far it leans back, length of a streamer. */
    record Fin(double from, double to, double high, double peak, double lean, double streamer) { }

    private static final double[] KNOT = { 0, 0.08, 0.2, 0.35, 0.5, 0.65, 0.8, 0.92, 1 };

    static double[] d(double... v) { return v; }

    private static Fin fin(double from, double to, double high, double peak, double lean) { return new Fin(from, to, high, peak, lean, 0); }

    /** Outline at position t: a smooth line through nine samples. */
    static double at(double[] line, double t) {
        for (int i = 1; i < KNOT.length; i++) if (t <= KNOT[i]) {
            double w = KNOT[i] - KNOT[i - 1], f = (t - KNOT[i - 1]) / w, a = line[i - 1], b = line[i];
            double ma = i == 1 ? (i == 1 ? 1.6 * (b - a) / w : 0) : (b - line[i - 2]) / (KNOT[i] - KNOT[i - 2]), mb = i == KNOT.length - 1 ? 0 : (line[i + 1] - a) / (KNOT[i + 1] - KNOT[i - 1]);
            double f2 = f * f, f3 = f2 * f; return Math.max(0.004, a * (2 * f3 - 3 * f2 + 1) + ma * w * (f3 - 2 * f2 + f) + b * (-2 * f3 + 3 * f2) + mb * w * (f3 - f2));
        }
        return line[line.length - 1];
    }

    static final double[] SLIM = d(0.015, 0.045, 0.068, 0.078, 0.074, 0.06, 0.04, 0.02, 0.012), FLAT = d(0.016, 0.048, 0.072, 0.080, 0.074, 0.058, 0.036, 0.018, 0.010), ROUND = d(0.03, 0.078, 0.112, 0.122, 0.112, 0.088, 0.055, 0.028, 0.018);

    static final Breed CHROMIS = new Breed(0, 0.17, d(0.03, 0.10, 0.19, 0.235, 0.22, 0.17, 0.105, 0.06, 0.055), d(0.03, 0.09, 0.165, 0.205, 0.195, 0.15, 0.09, 0.055, 0.05), SLIM,
            fin(0.28, 0.84, 0.13, 0.7, 0.5), null, fin(0.56, 0.84, 0.13, 0.5, 0.6), 0.36, 0.21, 0.62, 1, 0.16, 0.22, 0.13, 0.035, 0.042, 1, 20);
    static final Breed ANTHIAS = new Breed(1, 0.22, d(0.03, 0.095, 0.16, 0.185, 0.175, 0.14, 0.09, 0.055, 0.05), d(0.03, 0.085, 0.14, 0.165, 0.155, 0.12, 0.08, 0.05, 0.045), SLIM,
            new Fin(0.24, 0.86, 0.13, 0.75, 0.5, 0.14), null, fin(0.56, 0.82, 0.13, 0.5, 0.7), 0.52, 0.24, 0.74, 1, 0.24, 0.22, 0.13, 0.03, 0.038, 1.05, 24);
    static final Breed CLOWN = new Breed(2, 0.21, d(0.045, 0.12, 0.185, 0.215, 0.21, 0.175, 0.125, 0.085, 0.08), d(0.045, 0.11, 0.165, 0.19, 0.185, 0.155, 0.11, 0.08, 0.075), ROUND,
            fin(0.26, 0.88, 0.13, 0.75, 0.35), null, fin(0.6, 0.87, 0.14, 0.5, 0.4), 0.27, 0.15, -0.15, 1, 0.19, 0.23, 0.14, 0.04, 0.040, 1.25, 26);
    static final Breed BLUETANG = new Breed(3, 0.36, d(0.03, 0.13, 0.225, 0.265, 0.255, 0.205, 0.125, 0.06, 0.05), d(0.03, 0.12, 0.20, 0.235, 0.225, 0.18, 0.11, 0.055, 0.05), FLAT,
            fin(0.17, 0.92, 0.085, 0.45, 0.25), null, fin(0.46, 0.92, 0.08, 0.4, 0.3), 0.27, 0.215, 0.28, 1, 0.13, 0.20, 0.13, 0.075, 0.034, 0.8, 44);
    static final Breed YELLOWTANG = new Breed(4, 0.33, d(0.02, 0.075, 0.25, 0.335, 0.325, 0.26, 0.15, 0.06, 0.045), d(0.02, 0.065, 0.20, 0.285, 0.285, 0.225, 0.13, 0.055, 0.045), FLAT,
            fin(0.22, 0.93, 0.16, 0.55, 0.3), null, fin(0.42, 0.93, 0.15, 0.5, 0.35), 0.25, 0.2, 0.18, 1, 0.14, 0.20, 0.19, 0.115, 0.033, 0.8, 46);
    static final Breed BUTTERFLY = new Breed(5, 0.31, d(0.014, 0.055, 0.25, 0.345, 0.34, 0.275, 0.16, 0.06, 0.05), d(0.014, 0.05, 0.21, 0.30, 0.30, 0.24, 0.14, 0.055, 0.05), FLAT,
            fin(0.24, 0.95, 0.14, 0.72, 0.2), null, fin(0.5, 0.95, 0.15, 0.55, 0.2), 0.2, 0.135, 0.02, 1, 0.16, 0.18, 0.19, 0.095, 0.037, 0.8, 24);
    static final Breed EMPEROR = new Breed(6, 0.50, d(0.03, 0.12, 0.225, 0.275, 0.27, 0.225, 0.14, 0.07, 0.06), d(0.03, 0.115, 0.20, 0.25, 0.25, 0.20, 0.12, 0.065, 0.06), FLAT,
            fin(0.22, 0.95, 0.14, 0.82, 0.55), null, fin(0.5, 0.95, 0.14, 0.75, 0.5), 0.23, 0.17, -0.12, 1, 0.19, 0.21, 0.155, 0.075, 0.030, 0.8, 40);
    static final Breed IDOL = new Breed(7, 0.33, d(0.014, 0.055, 0.25, 0.345, 0.335, 0.26, 0.145, 0.06, 0.05), d(0.014, 0.05, 0.22, 0.31, 0.30, 0.235, 0.13, 0.055, 0.05), FLAT,
            new Fin(0.27, 0.95, 0.20, 0.22, 0.9, 0.95), null, fin(0.46, 0.95, 0.20, 0.3, 0.6), 0.19, 0.17, 0.12, 1, 0.19, 0.17, 0.20, 0.10, 0.032, 0.8, 44);
    static final Breed PARROT = new Breed(8, 0.72, d(0.06, 0.125, 0.175, 0.195, 0.185, 0.15, 0.10, 0.065, 0.062), d(0.055, 0.12, 0.165, 0.185, 0.175, 0.14, 0.095, 0.062, 0.058), ROUND,
            fin(0.24, 0.88, 0.085, 0.5, 0.35), null, fin(0.58, 0.87, 0.08, 0.5, 0.45), 0.25, 0.17, 0.38, 1, 0.14, 0.20, 0.15, 0.075, 0.021, 0.7, 20);
    static final Breed SILVER = new Breed(9, 0.27, d(0.016, 0.052, 0.085, 0.102, 0.096, 0.075, 0.045, 0.024, 0.022), d(0.02, 0.062, 0.10, 0.122, 0.114, 0.085, 0.05, 0.025, 0.022), SLIM,
            fin(0.42, 0.58, 0.09, 0.2, 0.5), null, fin(0.68, 0.84, 0.05, 0.2, 0.5), 0.25, 0.135, 0.68, 1, 0.07, 0.13, 0.11, 0.015, 0.027, 1.1, 34);
    static final Breed SHARK = new Breed(10, 2.5, d(0.012, 0.045, 0.075, 0.092, 0.088, 0.066, 0.04, 0.024, 0.020), d(0.010, 0.032, 0.058, 0.072, 0.07, 0.054, 0.032, 0.02, 0.017), d(0.014, 0.058, 0.082, 0.088, 0.078, 0.056, 0.032, 0.017, 0.012),
            fin(0.38, 0.52, 0.165, 0.5, 1.0), fin(0.78, 0.85, 0.045, 0.4, 0.9), fin(0.78, 0.84, 0.045, 0.4, 0.9), 0.24, 0.13, 0.62, 1.55, 0.085, 0.27, 0.095, 0.014, 0.0105, 0.75, 0);
    static final Breed WHALE = new Breed(11, 12, d(0.016, 0.045, 0.07, 0.088, 0.09, 0.078, 0.052, 0.026, 0.016), d(0.02, 0.062, 0.098, 0.112, 0.104, 0.078, 0.046, 0.022, 0.014), d(0.022, 0.07, 0.098, 0.108, 0.10, 0.076, 0.044, 0.02, 0.013),
            fin(0.62, 0.72, 0.03, 0.5, 1.0), null, null, 0.11, 0.19, 0.45, 1, 0, 0.30, 0.17, -0.02, 0.006, 0.55, 0);
    static final Breed LANTERN = new Breed(12, 0.24, d(0.03, 0.08, 0.115, 0.12, 0.105, 0.08, 0.05, 0.028, 0.024), d(0.035, 0.08, 0.11, 0.118, 0.104, 0.076, 0.046, 0.026, 0.022), SLIM,
            fin(0.38, 0.58, 0.10, 0.3, 0.6), null, fin(0.56, 0.78, 0.09, 0.3, 0.6), 0.24, 0.15, 0.55, 1, 0.1, 0.16, 0.11, 0.03, 0.046, 1, 28);
    static final Breed PREY = new Breed(13, 0.46, d(0.03, 0.08, 0.125, 0.145, 0.135, 0.105, 0.065, 0.035, 0.03), d(0.03, 0.08, 0.125, 0.145, 0.135, 0.105, 0.062, 0.034, 0.03), ROUND,
            fin(0.30, 0.78, 0.10, 0.4, 0.5), null, fin(0.58, 0.82, 0.09, 0.4, 0.5), 0.32, 0.19, 0.5, 1, 0.13, 0.19, 0.12, 0.035, 0.036, 1.15, 26);
    static final Breed GROUPER = new Breed(14, 0.66, d(0.035, 0.085, 0.14, 0.165, 0.158, 0.13, 0.09, 0.062, 0.06), d(0.045, 0.10, 0.15, 0.168, 0.155, 0.125, 0.085, 0.06, 0.057), ROUND,
            fin(0.28, 0.86, 0.095, 0.75, 0.35), null, fin(0.62, 0.84, 0.10, 0.6, 0.4), 0.24, 0.13, -0.15, 1, 0.14, 0.20, 0.16, 0.06, 0.026, 0.9, 50);

    /** Parts of the body, known to the shaders. */
    static final int BODY = 0, FIN = 1, PADDLE = 2, EYE = 3, FLUKE = 4;

    private double[] skin(double s, double a) {
        double up = Math.sin(a), side = Math.cos(a), h = up >= 0 ? at(back, s) : at(belly, s);
        return new double[] { 0.45 - s, h * up, at(width, s) * Math.signum(side) * Math.pow(Math.abs(side), 0.85) };
    }

    /** The body for a fish one metre long, looking along x. fine: 1 as good as it gets, less for shoals. */
    Mesh mesh(double fine) {
        Mesh m = new Mesh(); int rings = (int) (30 * fine), sides = 2 * (int) (9 * fine);
        for (int i = 0; i < rings; i++) for (int k = 0; k <= sides; k++) {
            double u = i / (rings - 1.0), s = Math.pow(u, 1.45), a = k * 2 * Math.PI / sides, e = 0.004; double[] p = skin(s, a), p1 = skin(Math.min(1, s + e), a), p0 = skin(Math.max(0, s - e), a), q1 = skin(s, a + 0.02), q0 = skin(s, a - 0.02);
            double ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2], bx = q1[0] - q0[0], by = q1[1] - q0[1], bz = q1[2] - q0[2];
            double[] n = Ground.unit(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx); if (n[1] * Math.sin(a) + n[2] * Math.cos(a) < 0) { n[0] = -n[0]; n[1] = -n[1]; n[2] = -n[2]; }
            m.point(p[0], p[1], p[2], n[0], n[1], n[2], s, p[1], BODY, Math.sin(a), 0, 0);
        }
        m.grid(0, rings, sides + 1);
        int tip = m.point(0.455, 0, 0, 1, 0, 0, 0, 0, BODY, 0, 0, 0); for (int k = 0; k < sides; k++) m.tri(tip, k, k + 1);
        ridge(m, dorsal, back, 1, fine); ridge(m, second, back, 1, fine); ridge(m, anal, belly, -1, fine);
        tail(m, fine);
        if (pelvic > 0) for (int z = -1; z <= 1; z += 2) paddle(m, 0.36, -at(belly, 0.36) * 0.9, z * at(width, 0.36) * 0.35, pelvic, -1.05, 0.25 * z, FIN, z, fine);
        double ps = look == 11 ? 0.28 : look == 10 ? 0.27 : 0.29, py = look == 10 || look == 11 ? -0.6 * at(belly, ps) : -0.18 * at(belly, ps);
        for (int z = -1; z <= 1; z += 2) paddle(m, ps, py, z * at(width, ps) * (look == 10 || look == 11 ? 0.75 : 0.93), pectoral, look == 10 ? -0.45 : look == 11 ? -0.6 : -0.25, (look == 10 ? 1.15 : look == 11 ? 0.75 : 0.5) * z, PADDLE, z, fine);
        for (int z = -1; z <= 1; z += 2) eye(m, z, fine);
        return m;
    }

    private void ridge(Mesh m, Fin f, double[] line, int sgn, double fine) {
        if (f == null) return;
        int cols = f.streamer > 0 ? 25 : Math.max(6, (int) (15 * fine)), rows = 4, first = m.points;
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) {
            double u = c / (cols - 1.0), w = r / (rows - 1.0), s = f.from + (f.to - f.from) * u, shape = u < f.peak ? 0.35 + 0.65 * Math.sin(u / f.peak * Math.PI / 2) : Math.pow(Math.cos((u - f.peak) / (1 - f.peak) * Math.PI / 2), 0.6) * 0.9 + 0.1;
            double thread = f.streamer * Math.exp(-Math.pow((u - f.peak) / 0.05, 2)), h = f.high * shape + thread * 0.45, over = Math.max(0, f.lean * h * w + thread * w * w * 0.9), base = at(line, s) * 0.88;
            m.point(0.45 - s - over, sgn * (base + (h + 0.12 * at(line, s)) * w), 0, 0, 0.15 * sgn, 1, s + over, sgn * (base + h * w), FIN, sgn, u, w);
        }
        m.grid(first, cols, rows);
    }

    private void tail(Mesh m, double fine) {
        int cols = 2 * (int) (7 * fine) + 1, rows = 5, first = m.points; boolean fluke = look == 11; double root = (at(back, 1) + at(belly, 1)) * 0.5;
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) {
            double q = 2.0 * c / (cols - 1) - 1, w = r / (rows - 1.0), a = Math.abs(q), lobe = q > 0 ? upper : 1, l = tailLong * (1 - fork * (1 - Math.pow(a, 1.35))) * (fork < 0 ? Math.sqrt(1 - 0.35 * a * a) / (1 - fork) : 1) * (q > 0 ? (1 + (lobe - 1) * a) : 1);
            double y = q * (root * 0.9 * (1 - w) + tailWide * lobe * Math.pow(w, 0.85)), x = 0.45 - 0.985 - l * w, s = 0.985 + l * w;
            if (fluke) m.point(x, 0.004, y * 1.0, 0, 1, 0, s, 0, FLUKE, q, q * 0.5 + 0.5, w); else m.point(x, y, 0, 0, 0, 1, s, y, FIN, q, q * 0.5 + 0.5, w);
        }
        m.grid(first, cols, rows);
    }

    /** One of the paired fins: a fan that starts at a point of the flank and points backwards. */
    private void paddle(Mesh m, double s, double y, double z, double len, double down, double out, int part, int side, double fine) {
        int cols = Math.max(5, (int) (8 * fine)), rows = 4, first = m.points; boolean wing = look == 10 || look == 11;
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) {
            double q = 2.0 * c / (cols - 1) - 1, w = r / (rows - 1.0), a = down + q * (wing ? 0.17 : 0.42) * (1 - (wing ? 0.45 : 0) * w), l = len * w * (1 - 0.35 * q * q) * (wing ? 1 - 0.12 * q : 1);
            double dx = -Math.cos(a) * Math.cos(out), dy = Math.sin(a) * (wing ? 0.7 : 1), dz = Math.sin(out); if (wing) { double k = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= k; dy /= k; dz /= k; }
            double rootY = q * 0.022 * (1 - w) * (wing ? 1.3 : 1);
            m.point(0.45 - s + dx * l, y + dy * l + (wing ? 0 : rootY), z + dz * l + (wing ? 0 : 0) , wing ? 0 : 0.2, wing ? 1 : 0.1, wing ? 0.2 * side : side, s - dx * l, y + dy * l, part, side, q * 0.5 + 0.5, w);
            if (wing) { int o = (m.points - 1) * Mesh.STRIDE; m.v[o] += (float) (q * -0.045 * (1 - 0.55 * w)); }
        }
        m.grid(first, cols, rows);
    }

    private void eye(Mesh m, int side, double fine) {
        int rows = 5, cols = Math.max(7, (int) (15 * fine)), first = m.points; double h = eyeUp >= 0 ? at(back, eyeAt) : at(belly, eyeAt), v = Math.min(0.9, Math.abs(eyeUp) / h), z = at(width, eyeAt) * Math.pow(1 - v * v, 0.425), dz = (at(width, eyeAt + 0.03) - at(width, eyeAt - 0.03)) / 0.06;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            double w = r / (rows - 1.0), a = c * 2 * Math.PI / (cols - 1), x = Math.cos(a) * w * eye, y = Math.sin(a) * w * eye, dome = eye * 0.42 * Math.sqrt(1 - 0.9 * w * w) - eye * 0.13;
            // the eye lies in the flank, it follows the slope of the head
            double[] n = Ground.unit(Math.cos(a) * w * 0.8 + dz * 0.8, Math.sin(a) * w * 0.8 + v * 0.5, 1);
            m.point(0.45 - eyeAt + x, eyeUp + y, side * (z - x * dz - Math.max(0, y) * v * 0.9 + dome), n[0], n[1], n[2] * side, eyeAt - x, eyeUp + y, EYE, side, x / eye, y / eye);
        }
        m.grid(first, rows, cols);
    }
}
