package aquarium;

/** The crab: walks sideways over the sand, pauses, and lifts its claws when something comes close. */
final class Crawler {
    double x, y, z, heading, walk, alarm, pause; private int way = 1; private double gx, gz;
    static final double SIZE = 0.34;

    void start(Reef r) { for (int i = 0; i < 80; i++) { z = -4.8 - 2.5 * r.rnd.nextDouble(); x = (r.rnd.nextDouble() * 2 - 1) * -z * 0.45; if (free(r, x, z)) break; } gx = x; gz = z; y = r.ground.sand(x, z); }
    private static boolean free(Reef r, double x, double z) { return r.ground.stoneAt(x, r.ground.sand(x, z) + 0.15, z) > 0.3; }

    void step(double dt, Reef r) {
        boolean near = false; for (Fish f : r.loners) if (Math.hypot(f.x - x, f.z - z) < 1.3 && f.y - y < 1.3) near = true; for (Reef.Scare s : r.scares) if (Math.hypot(s.x() - x, s.z() - z) < s.radius() + 0.5) near = true;
        alarm += ((near ? 1 : 0) - alarm) * Math.min(1, dt * 3);
        if (pause > 0) { pause -= dt; walk += (0 - walk) * Math.min(1, dt * 6); return; }
        double dx = gx - x, dz = gz - z, d = Math.hypot(dx, dz);
        if (d < 0.05) { pause = 1 + 6 * r.rnd.nextDouble(); way = r.rnd.nextBoolean() ? 1 : -1; for (int i = 0; i < 20; i++) { double nz = -4.6 - 3.4 * r.rnd.nextDouble(), nx = r.eye.edge(nz, 0) + (r.rnd.nextDouble() * 2 - 1) * -nz * 0.55; if (free(r, nx, nz) && free(r, (nx + x) / 2, (nz + z) / 2)) { gx = nx; gz = nz; break; } } return; }
        double v = 0.16 + 0.1 * r.music; x += dx / d * v * dt; z += dz / d * v * dt; y = r.ground.sand(x, z); walk += (1 - walk) * Math.min(1, dt * 6);
        // a crab goes sideways: it looks a quarter turn away from where it walks
        double want = Math.atan2(dz, dx) + way * Math.PI / 2, e = Math.atan2(Math.sin(want - heading), Math.cos(want - heading)); heading += e * Math.min(1, dt * 2.5);
    }
}
