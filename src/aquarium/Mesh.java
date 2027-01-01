package aquarium;

import java.util.Arrays;

/** A body made of triangles, twelve numbers a point: place (3), direction of the surface (3), colour and shade (4), two free values. */
final class Mesh {
    static final int STRIDE = 12;
    float[] v = new float[STRIDE * 256];
    int[] idx = new int[512];
    int points, indices;

    int point(double x, double y, double z, double nx, double ny, double nz, double r, double g, double b, double a, double e, double f) {
        if ((points + 1) * STRIDE > v.length) v = Arrays.copyOf(v, v.length * 2);
        int o = points * STRIDE;
        v[o] = (float) x; v[o + 1] = (float) y; v[o + 2] = (float) z; v[o + 3] = (float) nx; v[o + 4] = (float) ny; v[o + 5] = (float) nz;
        v[o + 6] = (float) r; v[o + 7] = (float) g; v[o + 8] = (float) b; v[o + 9] = (float) a; v[o + 10] = (float) e; v[o + 11] = (float) f;
        return points++;
    }

    void tri(int a, int b, int c) {
        if (indices + 3 > idx.length) idx = Arrays.copyOf(idx, idx.length * 2);
        idx[indices++] = a; idx[indices++] = b; idx[indices++] = c;
    }

    void quad(int a, int b, int c, int d) { tri(a, b, c); tri(a, c, d); }

    /** Connects a grid of points laid down row by row, starting at the point first. */
    void grid(int first, int rows, int cols) {
        for (int r = 0; r < rows - 1; r++) for (int c = 0; c < cols - 1; c++) { int a = first + r * cols + c; quad(a, a + 1, a + cols + 1, a + cols); }
    }

    /** Works out the directions of the surface from the triangles, for all points from first on. */
    void normals(int first) {
        float[] n = new float[points * 3];
        for (int i = 0; i < indices; i += 3) {
            int a = idx[i], b = idx[i + 1], c = idx[i + 2]; if (a < first || b < first || c < first) continue;
            int p = a * STRIDE, q = b * STRIDE, r = c * STRIDE;
            float ux = v[q] - v[p], uy = v[q + 1] - v[p + 1], uz = v[q + 2] - v[p + 2], wx = v[r] - v[p], wy = v[r + 1] - v[p + 1], wz = v[r + 2] - v[p + 2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
            for (int k : new int[] { a, b, c }) { n[3 * k] += nx; n[3 * k + 1] += ny; n[3 * k + 2] += nz; }
        }
        for (int i = first; i < points; i++) {
            double l = Math.sqrt(n[3 * i] * n[3 * i] + n[3 * i + 1] * n[3 * i + 1] + n[3 * i + 2] * n[3 * i + 2]); int o = i * STRIDE;
            if (l > 1e-12) { v[o + 3] = (float) (n[3 * i] / l); v[o + 4] = (float) (n[3 * i + 1] / l); v[o + 5] = (float) (n[3 * i + 2] / l); }
        }
    }

    /** A tube along the given line. Radius, shade and the two free values may change along the way; the far end is closed with a point. */
    void tube(double[][] line, double[] radius, int sides, double[] rgb, double[] shade, double[] e, double[] f) {
        int first = points, n = line.length; double ux = 0, uy = 0, uz = 0;
        for (int i = 0; i < n; i++) {
            double[] a = line[Math.max(0, i - 1)], b = line[Math.min(n - 1, i + 1)];
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-12; dx /= l; dy /= l; dz /= l;
            if (i == 0) { if (Math.abs(dy) < 0.9) { ux = -dz; uy = 0; uz = dx; } else { ux = 0; uy = -dz; uz = dy; } }
            double k = ux * dx + uy * dy + uz * dz; ux -= k * dx; uy -= k * dy; uz -= k * dz; l = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-12; ux /= l; uy /= l; uz /= l;
            double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
            for (int s = 0; s <= sides; s++) {
                double w = s * 2 * Math.PI / sides, c = Math.cos(w), q = Math.sin(w), nx = ux * c + wx * q, ny = uy * c + wy * q, nz = uz * c + wz * q;
                point(line[i][0] + nx * radius[i], line[i][1] + ny * radius[i], line[i][2] + nz * radius[i], nx, ny, nz, rgb[0], rgb[1], rgb[2], shade[i], e[i], f[i]);
            }
        }
        grid(first, n, sides + 1);
        double[] a = line[n - 2], b = line[n - 1]; double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-12, r = radius[n - 1];
        int tip = point(b[0] + dx / l * r, b[1] + dy / l * r, b[2] + dz / l * r, dx / l, dy / l, dz / l, rgb[0], rgb[1], rgb[2], shade[n - 1], e[n - 1], f[n - 1]);
        int ring = first + (n - 1) * (sides + 1);
        for (int s = 0; s < sides; s++) tri(ring + s, ring + s + 1, tip);
    }

    /** A box with rounded-off light at its edges; the free values carry the place on each side, 0 to 1, shade carries the number of the side. */
    void box(double w, double h, double d) {
        double[][] n = { { 0, 0, 1 }, { 0, 0, -1 }, { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 } };
        for (int s = 0; s < 6; s++) {
            double[] q = n[s]; double rx = s == 1 ? -1 : s < 2 || s > 3 ? 1 : 0, rz = s == 2 ? -1 : s == 3 ? 1 : 0, ux = 0, uy = s < 4 ? 1 : 0, uz = s == 4 ? -1 : s == 5 ? 1 : 0;
            int first = points;
            for (int k = 0; k < 4; k++) {
                double a = k == 1 || k == 2 ? 1 : 0, b = k > 1 ? 1 : 0, p = 2 * a - 1, r = 2 * b - 1;
                point((q[0] + rx * p + ux * r) * w / 2, (q[1] + uy * r) * h / 2, (q[2] + rz * p + uz * r) * d / 2, q[0], q[1], q[2], 1, 1, 1, s, a, 1 - b);
            }
            quad(first, first + 1, first + 2, first + 3);
        }
    }
}
