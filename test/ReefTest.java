package aquarium;

import java.util.ArrayList;
import java.util.List;

/** Checks of the reef's simulation. Needs no window, no card and no sound. */
public final class ReefTest {
    static int ok, failed;
    static void check(String what, boolean good) { synchronized (ReefTest.class) { if (good) ok++; else failed++; System.out.println((good ? "ok     " : "FAILED ") + what); } }

    static List<Fish> all(Reef r) { List<Fish> l = new ArrayList<>(); for (Reef.Shoal s : r.shoals) l.addAll(s.fish); l.addAll(r.loners); l.addAll(r.clowns); l.addAll(r.prey); return l; }

    static double sum(Reef r) { double s = 0; for (Fish f : all(r)) s += f.x + 3 * f.y + 7 * f.z; for (Reef.Medusa m : r.medusas) s += m.x + m.y; return s; }

    /** Hours of guests in a hurry, music and food: nobody leaves the water, lies in stone or is lost in numbers. */
    static void life(long seed, double hour) {
        Reef r = new Reef(seed); r.hour = hour; r.pace = 1; r.aspect(16 / 9.0); long points = 0, stone = 0, dry = 0, lost = 0; int most = 0, air = 0;
        for (int i = 0; i < 30 * 600; i++) {
            if (i % 900 == 0) r.summon(Habitat.GUESTS[i / 900 % Habitat.GUESTS.length]);
            if (i % 700 == 0) r.feed(300 + i % 1100, 500, 1920, 1080);
            if (i > 6000 && i < 12000) r.hear(0.8, i % 15 == 0 ? 1 : 0);
            r.step(1 / 30.0); most = Math.max(most, r.visitors.size()); air = Math.max(air, r.bubbles.size() + r.food.size());
            if (i % 10 == 0) for (Fish f : all(r)) { points++; if (!(Math.abs(f.x) < 200 && Math.abs(f.y) < 200 && Math.abs(f.z) < 200)) lost++; else { if (r.ground.clear(f.x, f.y, f.z) < -0.05) stone++; if (f.y > Ground.SURFACE) dry++; } }
        }
        check(String.format("reef %d at %.0f o'clock, ten minutes: none lost (%d), none out of the water (%d), in stone %.3f %% of the time, at most %d guests, %d small things", seed, hour, lost, dry, 100.0 * stone / points, most, air), lost == 0 && dry == 0 && stone < points * 0.002 && air < 1300);
    }

    static void guests() {
        StringBuilder stay = new StringBuilder(); boolean good = true;
        for (String g : Habitat.GUESTS) { Reef r = new Reef(4); r.pace = 1e9; r.aspect(1.6); boolean came = r.summon(g); double t = 0; while (t < 300 && !r.visitors.isEmpty()) { r.step(1 / 30.0); t += 1 / 30.0; } good &= came && t > 5 && t < 300; stay.append(String.format(" %s %.0f s", g, t)); }
        check("every guest comes and goes again:" + stay, good);
    }

    static void hunted() {
        double out = 0, turn = 0; int n = 0;
        for (double ratio : new double[] { 1.6, 2.667 }) {
            Reef r = new Reef(6); r.pace = 1e9; r.cats = true; r.aspect(ratio); double[] was = new double[3];
            for (int i = 0; i < 30 * 180; i++) {
                if (r.prey.size() == 3) { Fish f = r.prey.get(i / 200 % 3); double d = r.eye.deep(f.x, f.y, f.z); r.pawAt((r.eye.side(f.x, f.y, f.z) / d / r.eye.wide + 1) * 500, (1 - r.eye.over(f.x, f.y, f.z) / d / r.eye.high) * 500, 1000, 1000); }
                r.step(1 / 30.0); n = r.prey.size();
                for (int k = 0; k < n; k++) { Fish f = r.prey.get(k); double d = r.eye.deep(f.x, f.y, f.z); out = Math.max(out, Math.max(Math.abs(r.eye.side(f.x, f.y, f.z)) / d / r.eye.wide, Math.abs(r.eye.over(f.x, f.y, f.z)) / d / r.eye.high)); double h = Math.atan2(f.fz, f.fx); if (i > 30) turn = Math.max(turn, Math.abs(Math.IEEEremainder(h - was[k], 2 * Math.PI))); was[k] = h; }
            }
            r.cats = false; r.step(1 / 30.0); n += r.prey.size() == 0 ? 0 : 100;
        }
        check(String.format("cat cinema, hunted for three minutes on a tall and on a wide screen: %d fish, all in the picture (farthest %.2f of the way to the edge), sharpest turn of a body in one frame %.2f rad, gone when it ends", n, out, turn), n == 3 && out < 1 && turn < 0.3);
    }

    /** Of the two shoals that roam the open water (the red one hovers at its coral), over three reefs: speed, highest hop. */
    static double[] pace(double level, int every) {
        double v = 0, hop = 0; int n = 0;
        for (int seed = 12; seed < 15; seed++) {
            Reef r = new Reef(seed); r.hour = 13; r.pace = 1e9; r.aspect(1.6);
            for (int i = 0; i < 30 * 40; i++) { if (level > 0) r.hear(level, i % every == 0 ? 1 : 0); r.step(1 / 30.0); hop = Math.max(hop, r.hop); if (i > 300) for (Reef.Shoal s : r.shoals.subList(0, 2)) for (Fish f : s.fish) { v += f.speed(); n++; } }
        }
        return new double[] { v / n, hop };
    }

    static void dance() {
        double[] calm = pace(0, 1), loud = pace(0.8, 15);
        check(String.format("music: the roaming shoals swim %.2f times as fast and hop on the beat (%.2f); without music no hop (%.2f)", loud[0] / calm[0], loud[1], calm[1]), loud[0] > calm[0] * 1.2 && loud[1] > 0.3 && calm[1] == 0);
    }

    static void television() {
        Reef r = new Reef(4); r.pace = 1e9; r.hour = 12; r.aspect(1.6); r.summon("television"); java.awt.image.BufferedImage i = new java.awt.image.BufferedImage(Labels.TW, Labels.TH, 1); int changes = 0, was = 0, first = r.page;
        for (int k = 0; k < 30 * 60; k++) { r.step(1 / 30.0); if (k % 30 == 0) { Labels.teletext(i, r); int h = java.util.Arrays.hashCode(i.getRGB(0, 40, Labels.TW, Labels.TH - 40, null, 0, Labels.TW)); if (k > 0 && h != was) changes++; was = h; } }
        int held = r.page; while (!r.visitors.isEmpty()) r.step(1 / 30.0); r.summon("television");
        check("the television keeps its page (" + changes + " changes in a minute), the next one shows another", changes == 0 && held == first && r.page == first + 1);
    }

    static void mouse() {
        Reef a = new Reef(7), b = new Reef(7); for (Reef r : new Reef[] { a, b }) { r.hour = 0; r.aspect(1.6); }
        for (int i = 0; i < 900; i++) { b.pawAt(i * 37 % 1000, i * 53 % 1000, 1000, 1000); a.step(1 / 30.0); b.step(1 / 30.0); }
        check("the mouse moving over the tank at night leaves no trace", sum(a) == sum(b) && a.bubbles.size() == b.bubbles.size());
    }

    /** Measured in the picture, not at the eye: the eye can travel and the picture still stand. */
    static void wander() {
        Eye e = new Eye(); int n = 3600; double[] at = new double[n]; double far = 0;
        for (int t = 0; t < n; t++) { e.look(t, 3.2); at[t] = e.side(0, 2.5, -15) / e.deep(0, 2.5, -15) / e.wide / 2; far = Math.max(far, Math.abs(e.x)); }
        double least = 9, whole = 9, fast = 0; for (int t = 0; t + 400 < n; t++) { least = Math.min(least, range(at, t, 60)); whole = Math.min(whole, range(at, t, 400)); fast = Math.max(fast, Math.abs(at[t + 1] - at[t])); }
        check(String.format("the picture wanders: the reef behind moves by %.0f %% of the width or more in any minute, %.0f %% in any 400 seconds, never more than %.2f %% a second; the eye stays within %.2f m", 100 * least, 100 * whole, 100 * fast, far), least > 0.01 && whole > 0.4 && fast < 0.005 && far <= 3.2);
    }
    static double range(double[] v, int from, int n) { double lo = 9, hi = -9; for (int k = from; k <= from + n; k++) { lo = Math.min(lo, v[k]); hi = Math.max(hi, v[k]); } return hi - lo; }

    /** What crosses the picture comes in from outside and leaves it again, wherever the eye is looking. */
    static void edges(long seed) {
        Reef r = new Reef(seed); r.pace = 1e9; r.aspect(16 / 9.0); int popped = 0, seen = 0, n = 0;
        for (int round = 0; round < 2; round++) for (String g : new String[] { "whale", "shark", "turtle", "record", "floppies", "bottle" }) {
            if (!r.summon(g)) continue; Guest v = r.visitors.get(0); boolean first = true, in = false, was = false; n++;
            while (!r.visitors.isEmpty()) { r.step(1 / 30.0); was = r.eye.sees(v.x, v.y, v.z, 0.5); if (first && was) popped++; first = false; in |= was; }
            if (was) popped++; if (in) seen++;
        }
        check(String.format("reef %d: %d guests cross the picture, %d were seen, %d came or went in the middle of it", seed, n, seen, popped), n == 12 && seen == n && popped == 0);
    }

    static void same() {
        Reef a = new Reef(9), b = new Reef(9); for (Reef r : new Reef[] { a, b }) { r.hour = 12; r.aspect(1.6); for (int i = 0; i < 1500; i++) r.step(1 / 30.0); }
        check("the same seed gives the same reef", sum(a) == sum(b) && a.rock.indices == b.rock.indices);
    }

    public static void main(String[] a) throws Exception {
        List<Thread> work = new ArrayList<>();
        for (Runnable r : new Runnable[] { () -> life(1, 13), () -> life(2, 0), () -> life(3, 19), () -> { guests(); same(); }, ReefTest::hunted, ReefTest::dance, () -> edges(5), () -> edges(9), () -> { wander(); television(); mouse(); } }) { Thread t = new Thread(r); t.setUncaughtExceptionHandler((w, e) -> { e.printStackTrace(); check("no exception", false); }); t.start(); work.add(t); }
        for (Thread t : work) t.join();
        System.out.println("Reef: " + ok + " ok, " + failed + " failed"); System.exit(failed == 0 ? 0 : 1);
    }
}
