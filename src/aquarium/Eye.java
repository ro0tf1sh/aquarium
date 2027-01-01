package aquarium;

/** Where the tank is looked at from, and what the picture covers. */
final class Eye {
    double x, y = 2.35, z = 0, aspect = 16 / 9.0;
    /** The eye's own directions: to the right, up, ahead. */
    final double[] right = { 1, 0, 0 }, up = { 0, 1, 0 }, ahead = { 0, 0, -1 };
    /** Half the width and half the height of the picture at a distance of one metre. */
    double wide, high;
    static final double NEAR = 0.3, FAR = 80;

    /** The eye wanders slowly along the glass, from one side to the other in about four and a half minutes. The small second movement keeps it from repeating and is too weak to bring it to a halt on the way. It looks where it is going: turned back to the middle, the picture would hardly move. */
    void look(double t, double reach) {
        x = reach * (0.86 * Math.sin(t * 0.012) + 0.14 * Math.sin(t * 0.0051)); y = 2.35 + 0.22 * Math.sin(t * 0.029 + 2); z = 0.35 * Math.sin(t * 0.0237);
        double yaw = x * 0.06 + 0.03 * Math.sin(t * 0.0126 + 4), pitch = 0.035 + 0.012 * Math.sin(t * 0.033);
        // a very wide picture shows less height instead of bending the sides
        high = Math.tan(Math.toRadians(21.5)) * Math.pow(Math.min(1, 1.78 / aspect), 0.62); wide = high * aspect;
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        ahead[0] = sy * cp; ahead[1] = sp; ahead[2] = -cy * cp; right[0] = cy; right[1] = 0; right[2] = sy; up[0] = -sy * sp; up[1] = cp; up[2] = cy * sp;
    }

    /** World to picture, in the order the card expects. */
    float[] view() {
        float[] m = new float[16]; double a = (FAR + NEAR) / (NEAR - FAR), b = 2 * FAR * NEAR / (NEAR - FAR);
        double[][] r = { { right[0] / wide, right[1] / wide, right[2] / wide }, { up[0] / high, up[1] / high, up[2] / high }, { -ahead[0] * a, -ahead[1] * a, -ahead[2] * a }, ahead };
        for (int i = 0; i < 4; i++) { for (int c = 0; c < 3; c++) m[c * 4 + i] = (float) r[i][c]; m[12 + i] = (float) (-(r[i][0] * x + r[i][1] * y + r[i][2] * z) + (i == 2 ? b : 0)); }
        return m;
    }

    /** How far a place lies ahead. */
    double deep(double px, double py, double pz) { return (px - x) * ahead[0] + (py - y) * ahead[1] + (pz - z) * ahead[2]; }
    double side(double px, double py, double pz) { return (px - x) * right[0] + (py - y) * right[1] + (pz - z) * right[2]; }
    double over(double px, double py, double pz) { return (px - x) * up[0] + (py - y) * up[1] + (pz - z) * up[2]; }

    /** Where the picture ends at the depth pz: on the left (-1), on the right (1), and its middle (0). */
    double edge(double pz, double way) { return x + (pz - z) * (ahead[0] + right[0] * wide * way) / (ahead[2] + right[2] * wide * way); }

    /** Whether a ball can be seen. */
    boolean sees(double px, double py, double pz, double r) {
        double d = deep(px, py, pz); if (d < NEAR - r || d > FAR + r) return false; d = Math.max(0, d);
        return Math.abs(side(px, py, pz)) - r * (1 + wide) < d * wide && Math.abs(over(px, py, pz)) - r * (1 + high) < d * high;
    }

    /** The direction that belongs to a place in the picture, both from 0 to 1, counted from the upper left. */
    double[] through(double u, double v) {
        double a = (2 * u - 1) * wide, b = (1 - 2 * v) * high;
        return Ground.unit(ahead[0] + right[0] * a + up[0] * b, ahead[1] + right[1] * a + up[1] * b, ahead[2] + right[2] * a + up[2] * b);
    }
}
