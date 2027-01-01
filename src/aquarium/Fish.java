package aquarium;

/** One swimmer in the reef: where it is, where it looks, how its body bends. */
final class Fish {
    final Breed breed; final double size, chance;
    double x, y, z, vx, vy, vz;
    /** Where it looks; follows the movement like a body does, not at once. */
    double fx, fy, fz;
    double phase, bend, roll, beat = 0.6, sun = 0.6;
    /** What it is up to: a place it swims to, how long it stays there, how long it still dashes. */
    double gx, gy, gz, stay, dart, mood;
    boolean grazing;
    /** A fish that swims with its partner follows it. */
    Fish leader;

    Fish(Breed breed, double scale, double[] at, double heading, double chance) {
        this.breed = breed; this.size = breed.length() * scale; this.chance = chance; x = gx = at[0]; y = gy = at[1]; z = gz = at[2];
        fx = Math.cos(heading); fz = Math.sin(heading); vx = fx * 0.2; vz = fz * 0.2; phase = chance * 40; mood = chance * 6.28;
    }

    double speed() { return Math.sqrt(vx * vx + vy * vy + vz * vz); }

    /** Moves on by dt under the given push. turn: how fast it can turn round, in radians a second; steep: how steeply it may swim. */
    void move(double dt, double ax, double ay, double az, double min, double max, double turn, double steep) {
        vx += ax * dt; vy += ay * dt; vz += az * dt;
        double flat = Math.sqrt(vx * vx + vz * vz), v; if (Math.abs(vy) > steep * flat + 0.02) vy = Math.signum(vy) * (steep * flat + 0.02);
        v = speed(); double want = Math.max(min, Math.min(max, v)); if (v > 1e-6) { vx *= want / v; vy *= want / v; vz *= want / v; } else { vx = fx * want; vy = 0; vz = fz * want; }
        // the body turns in a curve; where it looks is where it swims
        double a = Math.atan2(fz, fx), b = Math.atan2(vz, vx), d = Math.atan2(Math.sin(b - a), Math.cos(b - a)), lim = turn * dt, step = Math.max(-lim, Math.min(lim, d * Math.min(1, 6 * dt)));
        // a very hard turn is made by the body, and the way follows the body
        if (Math.abs(d) > 0.9) { double c = a + Math.signum(d) * 0.9, k = Math.hypot(vx, vz); vx = Math.cos(c) * k; vz = Math.sin(c) * k; }
        a += step; double p = Math.asin(Math.max(-1, Math.min(1, fy))), q = Math.atan2(vy, Math.hypot(vx, vz)); p += (q - p) * Math.min(1, 3.5 * dt);
        fx = Math.cos(a) * Math.cos(p); fy = Math.sin(p); fz = Math.sin(a) * Math.cos(p);
        double rate = dt > 0 ? step / dt : 0; bend += (Math.max(-1.5, Math.min(1.5, rate * 0.5)) - bend) * Math.min(1, 7 * dt); roll += (Math.max(-0.35, Math.min(0.35, rate * 0.13)) - roll) * Math.min(1, 4 * dt);
        x += vx * dt; y += vy * dt; z += vz * dt;
        double effort = want / (size * 1.3 + 0.12); beat += (Math.min(1.5, 0.32 + 0.33 * effort) - beat) * Math.min(1, 4 * dt); phase += dt * Math.min(19, 3.2 + 4.4 * effort);
    }

    /** Places the fish somewhere else at once, looking into the given direction. */
    void put(double nx, double ny, double nz, double heading) { x = nx; y = ny; z = nz; fx = Math.cos(heading); fy = 0; fz = Math.sin(heading); double v = Math.max(0.1, speed()); vx = fx * v; vy = 0; vz = fz * v; }
}
