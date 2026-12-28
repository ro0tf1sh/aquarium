package aquarium;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/** Checks of the ear and of the day in the tank. Needs no window and no sound. Argument: a folder for pictures. */
public final class SelfTest {
    static int ok, failed;
    static void check(String what, boolean good) { if (good) ok++; else failed++; System.out.println((good ? "ok     " : "FAILED ") + what); }

    /** A bass drum on every beat, a quiet hiss in between. */
    static short[] drums(double seconds, double bpm, double gain, long seed) {
        int n = (int) (seconds * Ear.RATE); short[] s = new short[n]; Random r = new Random(seed); double every = 60 / bpm;
        for (int i = 0; i < n; i++) {
            double t = i / (double) Ear.RATE, since = t % every;
            double x = Math.sin(2 * Math.PI * 60 * since) * Math.exp(-since * 14) * 0.8 + r.nextGaussian() * 0.01 + Math.sin(2 * Math.PI * 880 * t) * 0.05;
            s[i] = (short) Math.max(-32768, Math.min(32767, Math.round(x * gain * 32767)));
        }
        return s;
    }

    static BufferedImage picture(Tank tank, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics(); tank.W = Tank.H * w / h; tank.paint(g, w, h); g.dispose(); return img;
    }

    static Tank tank(double hour) { Tank t = new Tank(42); t.hour = hour; t.pace = 1000; t.W = Tank.H * 16 / 9; return t; }

    static double schoolSpeed(Tank t) { double s = 0; for (Swimmer f : t.school) s += Math.hypot(f.vx, f.vy); return s / t.school.size(); }
    static double schoolDepth(Tank t) { double s = 0; for (Swimmer f : t.school) s += f.by; return s / t.school.size(); }

    public static void main(String[] a) throws Exception {
        File pictures = new File(a[0]); pictures.mkdirs();

        // --- the ear
        Ear ear = new Ear();
        ear.feed(new short[3 * Ear.RATE], 3 * Ear.RATE);
        check("silence: level 0, no beat", ear.level() == 0 && ear.takeBeats() == 0);
        short[] d = drums(10, 120, 1, 1);
        ear.feed(d, d.length);
        double loud = ear.level(); int beats = ear.takeBeats();
        check("bass drum at 120 a minute for 10 s: " + beats + " beats (20 fell), level " + String.format("%.2f", loud), beats >= 18 && beats <= 21 && loud > 0.15);
        check("asked again: the beats are counted once", ear.takeBeats() == 0);
        ear.feed(new short[3 * Ear.RATE], 3 * Ear.RATE);
        check("silence after the music: level back to 0, no beat", ear.level() < 0.01 && ear.takeBeats() == 0);

        Ear quiet = new Ear(); short[] q = drums(10, 120, 0.02, 1);
        quiet.feed(q, q.length);
        int quietBeats = quiet.takeBeats();
        check("the same drum fifty times quieter: " + quietBeats + " beats, level " + String.format("%.2f", quiet.level()), quietBeats >= 18 && quietBeats <= 21 && quiet.level() > 0.15);

        Ear fast = new Ear(); short[] f = drums(10, 174, 1, 2);
        fast.feed(f, f.length);
        int fastBeats = fast.takeBeats();
        check("drum at 174 a minute: " + fastBeats + " beats (29 fell)", fastBeats >= 26 && fastBeats <= 30);

        Ear tone = new Ear(); short[] s = new short[6 * Ear.RATE];
        for (int i = 0; i < s.length; i++) s[i] = (short) (Math.sin(2 * Math.PI * 1000 * i / Ear.RATE) * 12000);
        tone.feed(s, s.length);
        int toneBeats = tone.takeBeats();
        check("a steady tone: loud (" + String.format("%.2f", tone.level()) + "), at most the beat of its start (" + toneBeats + ")", tone.level() > 0.8 && toneBeats <= 1);

        Ear hum = new Ear(); short[] h = new short[6 * Ear.RATE];
        for (int i = 0; i < h.length; i++) h[i] = (short) (Math.sin(2 * Math.PI * 50 * i / Ear.RATE) * 12000);
        hum.feed(h, h.length);
        int humBeats = hum.takeBeats();
        check("a steady hum in the bass: at most the beat of its start (" + humBeats + ")", humBeats <= 1);

        Ear pieces = new Ear(); Random r = new Random(5); int at = 0, pieceBeats = 0;
        while (at < d.length) { int n = Math.min(d.length - at, 1 + r.nextInt(700)); short[] part = java.util.Arrays.copyOfRange(d, at, at + n); pieces.feed(part, n); at += n; pieceBeats += pieces.takeBeats(); }
        Ear whole = new Ear(); whole.feed(d, d.length);
        check("fed in pieces of any size: the same beats as in one piece (" + pieceBeats + ")", pieceBeats == whole.takeBeats() && Math.abs(pieces.level() - whole.level()) < 1e-9);

        Ear noise = new Ear(); short[] z = new short[4 * Ear.RATE];
        for (int i = 0; i < z.length; i++) z[i] = (short) (r.nextInt(7) - 3);
        noise.feed(z, z.length);
        check("the last bit flickering (a silent sound card): level 0, no beat", noise.level() == 0 && noise.takeBeats() == 0);

        // --- switching on and off in a hurry leaves one recorder at most, and none after the last off
        Ear hurry = new Ear();
        for (int i = 0; i < 6; i++) { hurry.start(); hurry.stop(); }
        hurry.start(); Thread.sleep(1500);
        long recorders = ProcessHandle.current().children().count();
        hurry.stop(); Thread.sleep(800);
        check("on and off seven times in a hurry: at most one recorder runs (" + recorders + "), none after the last off (" + ProcessHandle.current().children().count() + ")", recorders <= 1 && ProcessHandle.current().children().count() == 0);

        // --- the tank and the music
        Tank still = tank(13), same = tank(13);
        for (int i = 0; i < 600; i++) { still.step(1 / 30.0); same.step(1 / 30.0); }
        BufferedImage p1 = picture(still, 640, 360), p2 = picture(same, 640, 360); boolean equal = true;
        for (int x = 0; x < 640 && equal; x++) for (int y = 0; y < 360; y++) if (p1.getRGB(x, y) != p2.getRGB(x, y)) { equal = false; break; }
        check("without music: music and beat stay 0, and the same seed gives the same picture", still.music == 0 && still.beat == 0 && !still.listening() && equal);

        Tank dance = tank(13); int before = 0, most = 0; double topBeat = 0;
        for (int i = 0; i < 600; i++) { dance.step(1 / 30.0); }
        before = dance.bubbleCount();
        for (int i = 0; i < 600; i++) { dance.hear(0.8, i % 15 == 0 ? 1 : 0); dance.step(1 / 30.0); most = Math.max(most, dance.bubbleCount()); topBeat = Math.max(topBeat, dance.beat); }
        check("with music (a beat every half second): more bubbles (" + before + " before, up to " + most + "), music " + String.format("%.2f", dance.music) + ", beat up to " + String.format("%.2f", topBeat),
                most > before + 6 && most <= 170 && dance.music > 0.75 && dance.music <= 0.8 && topBeat > 0.8);
        double livelier = schoolSpeed(dance) / schoolSpeed(still);
        javax.imageio.ImageIO.write(picture(dance, 1280, 720), "png", new File(pictures, "music.png"));
        for (int i = 0; i < 300; i++) { dance.hear(0, 0); dance.step(1 / 30.0); }
        check("the music stops: after ten seconds music and beat are 0 again", dance.music == 0 && dance.beat == 0);
        check("a wild value from outside is cut to 0..1", clamp(5) == 1 && clamp(-3) == 0);
        Tank storm = tank(13);
        for (int i = 0; i < 3000; i++) { storm.hear(1, 5); storm.step(1 / 30.0); }
        check("a beat in every frame for 100 s: the bubbles stay within bounds (" + storm.bubbleCount() + ")", storm.bubbleCount() <= 170);
        System.out.println("       (shoal with music " + String.format("%.2f", livelier) + " times as fast as without)");

        // --- the day in the tank
        check("light: noon 1, night 0", tank(13).daylight() == 1 && tank(1).daylight() == 0 && tank(23.5).daylight() == 0);
        check(String.format("low sun: %.2f at 7, %.2f at 19, 0 at noon and at night", tank(7).twilight(), tank(19).twilight()), tank(7).twilight() > 0.7 && tank(19).twilight() > 0.7 && tank(13).twilight() == 0 && tank(1).twilight() == 0);
        Tank quick = tank(0); quick.dayLength = 240;
        for (int i = 0; i < 1800; i++) quick.step(1 / 30.0);
        double six = quick.hourNow();
        for (int i = 0; i < 5400; i++) quick.step(1 / 30.0);
        check(String.format("a day in four minutes, started at midnight: %.2f o'clock after one minute, %.2f after four", six, quick.hourNow()), Math.abs(six - 6) < 0.01 && (quick.hourNow() < 0.01 || quick.hourNow() > 23.99));
        Tank fixed = tank(7);
        for (int i = 0; i < 900; i++) fixed.step(1 / 30.0);
        check("a fixed hour stays", fixed.hourNow() == 7);
        // averaged over two minutes: a single moment says little about a shoal that wanders
        Tank noon = tank(13), night = tank(1); double sn = 0, sd = 0, dn = 0, dd = 0; int looks = 0;
        for (int i = 0; i < 4500; i++) {
            noon.step(1 / 30.0); night.step(1 / 30.0);
            if (i >= 900 && i % 30 == 0) { sd += schoolSpeed(noon); sn += schoolSpeed(night); dd += schoolDepth(noon); dn += schoolDepth(night); looks++; }
        }
        check(String.format("at night the shoal is slower (%.0f against %.0f by day) and lower (%.0f against %.0f)", sn / looks, sd / looks, dn / looks, dd / looks),
                sn < sd * 0.88 && dn > dd + 30);
        boolean inside = true; for (Swimmer fish : night.school) if (fish.by > night.bed(fish.bx) || fish.by < 0 || fish.bx < -50 || fish.bx > night.W + 50) inside = false;
        check("at night the shoal stays in the water and above the ground", inside);
        BufferedImage dawn = picture(tank(7), 640, 360), midday = picture(tank(13), 640, 360), dark = picture(tank(1), 640, 360);
        int rd = dawn.getRGB(5, 80) >> 16 & 255, bd = dawn.getRGB(5, 80) & 255, rm = midday.getRGB(5, 80) >> 16 & 255, bm = midday.getRGB(5, 80) & 255, rn = dark.getRGB(5, 80) >> 16 & 255;
        check("the water near the surface: warmer at 7 (red " + rd + ", blue " + bd + ") than at noon (red " + rm + ", blue " + bm + "), dark at night (red " + rn + ")", rd > rm + 10 && rd - bd > rm - bm + 20 && rn < 12);
        javax.imageio.ImageIO.write(picture(fixed, 1280, 720), "png", new File(pictures, "dawn.png"));
        javax.imageio.ImageIO.write(picture(night, 1280, 720), "png", new File(pictures, "night.png"));

        // --- cat cinema: a hunted fish turns at the glass, it is not thrown back on the spot
        Tank hunt = tank(13); hunt.cats = true; hunt.step(1 / 30.0);
        double[] heading = new double[hunt.prey.size()]; int jumps = 0, outside = 0; double sharpest = 0;
        for (int i = 0; i < 30 * 240; i++) {
            // a paw that drives one of the fish from the middle of the tank against the glass
            Swimmer chased = hunt.prey.get(i / 900 % hunt.prey.size());
            double px = chased.bx + (chased.bx > hunt.W / 2 ? -120 : 120), py = chased.by + (i / 450 % 2 == 0 ? 60 : -60);
            hunt.pawAt((px - Math.sin(hunt.t * 0.05) * 40) * 720 / Tank.H, py * 720 / Tank.H, 1280, 720);
            for (int k = 0; k < heading.length; k++) heading[k] = Math.atan2(hunt.prey.get(k).vy, hunt.prey.get(k).vx);
            hunt.step(1 / 30.0);
            for (int k = 0; k < heading.length; k++) {
                Swimmer fish = hunt.prey.get(k); double turn = Math.atan2(fish.vy, fish.vx) - heading[k]; turn = Math.abs(Math.atan2(Math.sin(turn), Math.cos(turn)));
                sharpest = Math.max(sharpest, turn); if (turn > 0.5) jumps++;
                if (fish.bx < 0 || fish.bx > hunt.W || fish.by < 40 || fish.by > hunt.bed(fish.bx)) outside++;
            }
        }
        check(String.format("cat cinema, four minutes hunted against the glass: no fish is turned on the spot (sharpest turn in one frame %.2f rad) and none leaves the picture (%d)", sharpest, outside), jumps == 0 && outside == 0 && sharpest < 0.3);

        // --- the options
        File shot = new File(pictures, "option.png");
        Main.main(new String[] { "--snapshot", shot.getPath(), "--size", "320x180", "--at", "3", "--hour", "19", "--day", "10", "--music", "--seed", "7" });
        check("--snapshot with --day and --music writes a picture and starts no recorder", shot.length() > 1000 && ProcessHandle.current().children().count() == 0);

        System.out.println("Result: " + ok + " ok, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static double clamp(double v) { Tank t = tank(13); t.hear(v, 0); for (int i = 0; i < 600; i++) { t.hear(v, 0); t.step(1 / 30.0); } return Math.round(t.music * 1000) / 1000.0; }
}
