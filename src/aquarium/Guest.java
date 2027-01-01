package aquarium;

import java.util.ArrayList;
import java.util.List;

/** Somebody or something that comes by, stays for a while and is gone again. */
abstract class Guest {
    double t, x, y, z; boolean done;
    abstract void step(double dt, Reef r);
    abstract void show(Stage s);

    static Guest named(String name, Reef r) {
        return switch (name) {
            case "whale" -> new Swims(r, Breed.WHALE, 19.5, 17.5, 5.1, 0.95, 4.2, 9);
            case "shark" -> new Swims(r, Breed.SHARK, 13.5, 6.2, 3.3, 1.05, 2.9, 15);
            case "turtle" -> new Swims(r, null, 11, 5.4, 3.6, 0.42, 0, 0);
            case "record" -> new Swims(r, null, 10, 5.6, 3.7, 0.55, 0, 1);
            case "floppies" -> new Disks(r);
            case "cassette", "television", "tapehead" -> new Sinks(r, name);
            case "bottle" -> new Floats(r);
            default -> null;
        };
    }

    /** Crosses the picture in a wide curve: in from the far side, closer in the middle, out again. */
    static final class Swims extends Guest {
        final Breed breed; final boolean record; private final double far, close, level, speed, radius, force; private final int dir; private final double span, start; private double lift, heading, bend, roll, phase, px, py, pz, fy; boolean first = true;

        Swims(Reef r, Breed breed, double far, double close, double level, double speed, double radius, double force) {
            this.breed = breed; this.record = breed == null && force == 1; this.far = far; this.close = close; this.level = level + r.rnd.nextGaussian() * 0.35; this.speed = speed; this.radius = radius; this.force = force; dir = r.rnd.nextBoolean() ? 1 : -1;
            span = (r.eye.edge(-far, 1) - r.eye.edge(-far, -1)) / 2 + (breed == null ? 1.5 : breed.length() * 0.9 + 1); start = (r.eye.edge(-far, 1) + r.eye.edge(-far, -1)) / 2; x = start - dir * span; z = -far; y = level; heading = dir > 0 ? 0 : Math.PI;
        }

        @Override void step(double dt, Reef r) {
            t += dt; double way = t * speed / (2 * span), u = Math.min(1, way); if (way >= 1 && !r.eye.sees(x, y, z, breed == null ? 1.4 : breed.length())) done = true;
            double nx = start + dir * span * (2 * way - 1), nz = -far + (far - close) * Math.pow(Math.sin(Math.PI * u), 2), ny = level + 0.35 * Math.sin(t * 0.33) + lift;
            // over the stones, not through them
            double size = breed == null ? 0.9 : breed.length() * 0.28, need = size + 0.25, c = r.ground.clear(nx + dir * size, ny, nz); if (breed != Breed.WHALE) lift += (c < need ? 0.9 : lift > 0 ? -0.18 : 0) * dt; lift = Math.max(0, Math.min(Ground.SURFACE - 1.3 - level, lift));
            if (!first && dt > 0) { double want = Math.atan2(nz - pz, nx - px), d = Math.atan2(Math.sin(want - heading), Math.cos(want - heading)), step = d * Math.min(1, 2.5 * dt); heading += step; bend += (Math.max(-0.5, Math.min(0.5, step / dt * 0.8)) - bend) * Math.min(1, 2 * dt); roll += (Math.max(-0.5, Math.min(0.5, step / dt * 0.7)) - roll) * Math.min(1, 1.5 * dt); fy += (Math.max(-0.5, Math.min(0.5, (ny - py) / (dt * speed))) - fy) * Math.min(1, 1.5 * dt); } else heading = dir > 0 ? 0 : Math.PI;
            first = false; px = x = nx; py = y = ny; pz = z = nz; phase += dt * (breed == Breed.WHALE ? 1.15 : breed == Breed.SHARK ? 3.1 : record ? 2.6 + r.beat * 3 * r.music : 1.7);
            if (radius > 0) r.scares.add(new Reef.Scare(x, y, z, radius, force));
            if (breed == null && !record && r.rnd.nextDouble() < dt * 0.25) for (int i = 0; i < 4; i++) r.bubble(x + dir * 0.6, y + 0.1 + i * 0.05, z, 0.015 + 0.02 * r.rnd.nextDouble());
        }

        @Override void show(Stage s) {
            double cy = Math.sqrt(1 - fy * fy), fx = Math.cos(heading) * cy, fz = Math.sin(heading) * cy; float[] c = { (float) x, (float) y, (float) z, (float) (breed == null ? record ? 0.62 : 1.35 : breed.length()), (float) fx, (float) fy, (float) fz, (float) phase, (float) bend, (float) (roll + (record ? 0.45 + 0.15 * Math.sin(t * 0.7) : 0)), breed == Breed.SHARK ? 0.9f : 1f, 0.3f, 1, 1, 1, 1 };
            if (breed != null) s.life(breed, breed.look(), breed == Breed.WHALE ? 1 : 0, c); else if (record) s.life("record", 21, 3, c); else s.life("turtle", 20, 2, c);
        }
    }

    /** A loose shoal of floppy disks. */
    static final class Disks extends Guest {
        private final double[][] disk; private final int dir; private final double depth, span, start, level; private final boolean[] out; private static final int[] CASE = { 0x2a3f74, 0x1b1d22, 0x7c2b2b, 0x3f6b4a, 0xc79a2a };
        private final List<double[]> tone = new ArrayList<>(); private final double[] sun;

        Disks(Reef r) {
            dir = r.rnd.nextBoolean() ? 1 : -1; depth = 6.5 + 2 * r.rnd.nextDouble(); span = (r.eye.edge(-depth, 1) - r.eye.edge(-depth, -1)) / 2 + 3.5; start = (r.eye.edge(-depth, 1) + r.eye.edge(-depth, -1)) / 2; level = 3.2 + r.rnd.nextDouble(); disk = new double[12][]; out = new boolean[12]; sun = new double[12]; java.util.Arrays.fill(sun, 1);
            for (int i = 0; i < disk.length; i++) { disk[i] = new double[] { r.rnd.nextGaussian() * 0.95, r.rnd.nextGaussian() * 0.5, r.rnd.nextGaussian() * 0.8, r.rnd.nextDouble() * 6.28, 0.30 + 0.08 * r.rnd.nextDouble() }; tone.add(Growth.hue(CASE[r.rnd.nextInt(CASE.length)])); }
        }
        @Override void step(double dt, Reef r) { t += dt; x = start + dir * (t * 0.5 - span); z = -depth; y = level + 0.25 * Math.sin(t * 0.4); if (t * 0.5 > 2 * span && !r.eye.sees(x, y, z, 3)) done = true; for (int i = 0; i < disk.length; i++) { double[] p = at(i); double c = r.ground.clear(p[0], p[1], p[2]); if (c < 0.5) disk[i][1] += dt * 0.8; sun[i] += (r.ground.sun(p[0], p[1], p[2]) - sun[i]) * Math.min(1, dt * 3); } }
        private double[] at(int i) { double[] d = disk[i]; return new double[] { x + d[0] + 0.15 * Math.sin(t * 0.8 + d[3]), y + d[1] + 0.12 * Math.sin(t * 1.3 + d[3]), z + d[2] + 0.15 * Math.cos(t * 0.6 + d[3]) }; }
        @Override void show(Stage s) { for (int i = 0; i < disk.length; i++) { double[] d = disk[i], p = at(i); s.find("floppy", 2, p[0], p[1], p[2], d[4], 0.5 * Math.sin(t * 0.9 + d[3]) + dir * 0.25, 0.25 * Math.sin(t * 1.1 + d[3]), 0.3 * Math.sin(t * 1.3 + d[3] + 1.2), tone.get(i), sun[i], 0, 0); } }
    }

    /** A find that sinks to the sand, rests there for a while and is swallowed by it. */
    static final class Sinks extends Guest {
        private final String name; private final double size, height, stay, turn, lean, chance, gx, gz, tilt; private double fall = 0.1, land, rest, reel, sun = 1; private boolean down; final double[][] tape;

        Sinks(Reef r, String name) {
            this.name = name; size = name.equals("cassette") ? 0.95 : name.equals("television") ? 0.95 : 0.42; height = name.equals("cassette") ? 0.315 * size : name.equals("television") ? 0.59 * size : 0.58 * size; stay = name.equals("television") ? 75 : 45; chance = r.rnd.nextDouble();
            // each television shows one page for as long as it glows, the next one shows the next page
            if (name.equals("television") && r.visitors.stream().noneMatch(g -> g instanceof Sinks s && s.name.equals(name))) r.page++;
            double a = 0, b = -6.5; double best = -9;
            for (int i = 0; i < 60; i++) { double nz = -5.6 - 2.6 * r.rnd.nextDouble(), nx = r.eye.edge(nz, (r.rnd.nextDouble() * 2 - 1) * 0.6), c = Math.min(1.2, r.ground.stoneAt(nx, r.ground.sand(nx, nz) + 0.4, nz)); for (Guest g : r.visitors) if (g instanceof Sinks) c = Math.min(c, Math.hypot(g.x - nx, g.z - nz) - 1.2); if (c > best) { best = c; a = nx; b = nz; } }
            gx = a; gz = b; x = gx; z = gz; y = Ground.SURFACE + 0.5; turn = (r.rnd.nextDouble() - 0.5) * 0.9 - gx * 0.05; lean = (r.rnd.nextBoolean() ? 1 : -1) * (0.08 + 0.10 * r.rnd.nextDouble()); tilt = name.equals("cassette") ? -0.32 : -0.10;
            tape = name.equals("cassette") ? new double[46][] : null; if (tape != null) for (int i = 0; i < tape.length; i++) tape[i] = new double[] { x, y + i * 0.05, z };
        }

        @Override void step(double dt, Reef r) {
            t += dt; double ground = r.ground.sand(gx, gz) + height * 0.93;
            if (!down) {
                // it falls like a leaf: slides to one side, catches itself, slides to the other
                fall += (0.62 - fall) * dt; y -= fall * (0.75 + 0.35 * Math.abs(Math.cos(t * 1.1))) * dt; double free = Math.min(1, (y - ground) / 2); x = gx + Math.sin(t * 1.1 + chance * 6) * 0.45 * free; z = gz + Math.cos(t * 0.8) * 0.2 * free; reel += dt * 3;
                if (r.rnd.nextDouble() < dt * 9) r.bubble(x + r.rnd.nextGaussian() * size * 0.25, y + height * 0.6, z + r.rnd.nextGaussian() * 0.1, 0.012 + 0.03 * r.rnd.nextDouble());
                if (y <= ground) { y = ground; down = true; for (int i = 0; i < 14; i++) r.bubble(x + r.rnd.nextGaussian() * size * 0.4, y - height * 0.6, z + r.rnd.nextGaussian() * 0.25, 0.01 + 0.02 * r.rnd.nextDouble()); }
                r.scares.add(new Reef.Scare(x, y, z, 1.5, 9));
            } else { land += dt; rest += dt; if (rest > stay) { y -= 0.07 * dt; if (rest > stay + 2.6 * height / 0.07) done = true; } }
            sun += (r.ground.sun(x, y + height, z) - sun) * Math.min(1, dt * 3);
            if (name.equals("television")) { double p = power(); if (p > 0) r.lamps.add(new double[] { x + Math.sin(turn) * 0.7, y + 0.1, z + 0.75, 3.6, 0.28 * p, 0.62 * p, 0.85 * p }); }
            if (tape != null) {
                double[] a = tape[0]; a[0] = x - Math.sin(roll()) * height * 0.95; a[1] = y + Math.cos(roll()) * height * 0.95; a[2] = z;
                for (int i = 1; i < tape.length; i++) { double[] p = tape[i], q = tape[i - 1]; double k = i / 46.0; p[1] += (down ? 0.16 : 0.34) * dt; p[0] += (Math.sin(t * 0.9 + i * 0.33) * 0.30 + 0.10 * Math.sin(t * 0.37)) * k * dt; p[2] += Math.cos(t * 0.7 + i * 0.27) * 0.22 * k * dt; double dx = p[0] - q[0], dy = p[1] - q[1], dz = p[2] - q[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9, seg = 0.062; p[0] = q[0] + dx / l * seg; p[1] = q[1] + dy / l * seg; p[2] = q[2] + dz / l * seg; }
            }
        }

        private double roll() { double f = down ? Math.exp(-land * 2.2) : 1; return lean * (1 - f) + f * 0.42 * Math.sin(t * 1.1 + chance * 6 + 1.3); }

        /** Brightness of the tube: it comes on after landing, glows, stutters a few times and then stays dark for good. */
        private double power() {
            if (!down) return 0; double r = land, calm = 0.97 + 0.03 * Math.sin(t * 0.9);
            if (r < 1.0) return 0; if (r < 1.25) return 1.5; if (r < 2.2) return (r - 1.25) * calm; if (r < stay - 9) return calm; double q = r - stay + 9; if (q < 0.4) return 0.15; if (q < 1.4) return 0.9 * calm; if (q < 1.9) return 0; if (q < 2.4) return 0.6; if (q < 3.1) return 0; return q < 3.25 ? 0.5 : 0;
        }

        @Override void show(Stage s) {
            double f = down ? Math.exp(-land * 2.2) : 1, ry = turn + f * 0.5 * Math.sin(t * 0.7), rx = tilt * (1 - f) + f * 0.35 * Math.sin(t * 0.9 + 2);
            s.find(name, name.equals("cassette") ? 0 : name.equals("television") ? 1 : 3, x, y, z, size, ry, rx, roll(), new double[] { 1, 1, 1 }, sun, reel, power()); if (tape != null) s.ribbon(tape, 0.026, t, sun);
        }
    }

    /** A corked bottle with a note inside, riding the surface. */
    static final class Floats extends Guest {
        private final int dir; private final double span, start;
        Floats(Reef r) { dir = r.rnd.nextBoolean() ? 1 : -1; z = -15.5; start = (r.eye.edge(z, 1) + r.eye.edge(z, -1)) / 2; span = (r.eye.edge(z, 1) - r.eye.edge(z, -1)) / 2 + 2.5; }
        @Override void step(double dt, Reef r) { t += dt; x = start + dir * (t * 0.30 - span); y = Ground.SURFACE - 0.12 + 0.10 * Math.sin(t * 0.9); if (t * 0.30 > 2 * span && !r.eye.sees(x, y, z, 1.7)) done = true; }
        @Override void show(Stage s) { s.find("bottle", 4, x, y, z, 1.7, dir > 0 ? 0.3 : Math.PI - 0.3, 0.15 * Math.sin(t * 0.6), 0.32 + 0.16 * Math.sin(t * 1.1), new double[] { 1, 1, 1 }, 1, 0, 0); }
    }
}
