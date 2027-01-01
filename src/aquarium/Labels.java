package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** What is printed on the finds, and what the old television still receives. */
final class Labels {
    private static Graphics2D pen(BufferedImage i) { Graphics2D g = i.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); return g; }
    private static final Color CLEAR = new Color(0, 0, 0, 0);

    static BufferedImage cassette() {
        int w = 1024, h = 648; BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D g = pen(i);
        g.setColor(new Color(0x26292f)); g.fillRoundRect(0, 0, w, h, 44, 44); g.setColor(new Color(0x34383f)); g.setStroke(new BasicStroke(5)); g.drawRoundRect(12, 12, w - 24, h - 24, 36, 36);
        g.setColor(new Color(0xf1e7cf)); g.fillRoundRect(64, 52, w - 128, 410, 26, 26); g.setColor(new Color(0xd9542b)); g.fillRect(64, 148, w - 128, 30); g.setColor(new Color(0xe89a2f)); g.fillRect(64, 178, w - 128, 30); g.setColor(new Color(0x2f8f8a)); g.fillRect(64, 208, w - 128, 30);
        g.setColor(new Color(0x2a2a30)); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 62)); g.drawString("A", 90, 122); g.setFont(new Font(Font.SERIF, Font.ITALIC, 52)); g.drawString("Songs from below", 176, 120); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 40)); g.drawString("C90", 850, 120); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 26)); g.drawString("CrO2  70 µs EQ", 96, 440); g.drawString("NR  [ ] in  [x] out", 700, 440);
        g.setColor(new Color(0x16191e)); g.fillRoundRect(230, 262, w - 460, 150, 74, 74); g.setColor(new Color(0x3a2a20)); g.fillRoundRect(424, 284, 176, 106, 10, 10); g.setColor(new Color(255, 255, 255, 40)); for (int k = 0; k < 5; k++) g.fillRect(440 + k * 36, 292, 4, 24);
        for (int s = -1; s <= 1; s += 2) { double cx = 512 + s * 196, cy = 337; g.setColor(new Color(0x3a2a20)); g.fill(new Ellipse2D.Double(cx - 70, cy - 70, 140, 140)); g.setColor(new Color(0xf3efe6)); g.fill(new Ellipse2D.Double(cx - 52, cy - 52, 104, 104)); g.setColor(new Color(0x14171b)); g.fill(new Ellipse2D.Double(cx - 34, cy - 34, 68, 68)); g.setColor(new Color(0xf3efe6)); for (int k = 0; k < 6; k++) { double a = k * Math.PI / 3; g.setStroke(new BasicStroke(13)); g.draw(new java.awt.geom.Line2D.Double(cx + Math.cos(a) * 38, cy + Math.sin(a) * 38, cx + Math.cos(a) * 21, cy + Math.sin(a) * 21)); } }
        Path2D foot = new Path2D.Double(); foot.moveTo(210, h - 8); foot.lineTo(256, 496); foot.lineTo(768, 496); foot.lineTo(814, h - 8); foot.closePath(); g.setColor(new Color(0x1b1e23)); g.fill(foot); g.setColor(new Color(0x3c4048)); g.setStroke(new BasicStroke(4)); g.draw(foot);
        g.setColor(new Color(0x07080a)); for (double x : new double[] { 300, 372, 652, 724 }) g.fill(new Ellipse2D.Double(x - 15, 575, 30, 30));
        for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) { double cx = 36 + x * (w - 72), cy = 36 + y * (h - 72); g.setColor(new Color(0x9aa0a8)); g.fill(new Ellipse2D.Double(cx - 13, cy - 13, 26, 26)); g.setColor(new Color(0x2b2e33)); g.setStroke(new BasicStroke(4)); g.draw(new java.awt.geom.Line2D.Double(cx - 8, cy, cx + 8, cy)); g.draw(new java.awt.geom.Line2D.Double(cx, cy - 8, cx, cy + 8)); }
        g.dispose(); return i;
    }

    static BufferedImage floppy() {
        int s = 512; BufferedImage i = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB); Graphics2D g = pen(i); Path2D c = new Path2D.Double(); c.moveTo(8, 0); c.lineTo(s - 50, 0); c.lineTo(s, 50); c.lineTo(s, s); c.lineTo(0, s); c.lineTo(0, 8); c.closePath();
        // the case is left white here and gets its colour later
        g.setColor(new Color(0xffffff)); g.fill(c); g.setColor(new Color(0xa9b0b8)); g.fillRoundRect(130, 0, 260, 168, 8, 8); g.setColor(new Color(0x7d848c)); g.drawRect(130, 0, 260, 168); g.setColor(new Color(0x15171b)); g.fillRect(300, 22, 56, 124);
        g.setColor(new Color(0xf4efe0)); g.fillRoundRect(52, 218, 408, 294, 16, 16); g.setColor(new Color(0xc8402c)); g.fillRect(52, 236, 408, 34); g.setColor(new Color(0x9db4c4)); for (int k = 0; k < 4; k++) g.fillRect(76, 322 + k * 46, 360, 3); g.setColor(new Color(0x24347a)); g.setFont(new Font(Font.SERIF, Font.ITALIC | Font.BOLD, 40)); g.drawString("REEF.EXE", 84, 314); g.drawString("backup (old!)", 84, 406); g.setColor(new Color(0x2a2a2a)); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20)); g.drawString("2HD 1.44 MB", 318, 500);
        g.setColor(new Color(0x08090b)); g.fillRect(16, s - 44, 26, 26); g.fillRect(s - 42, s - 44, 26, 26); g.dispose(); return i;
    }

    static BufferedImage television() {
        int w = 800, h = 608; BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D g = pen(i); java.util.Random r = new java.util.Random(3); g.setColor(CLEAR); g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x5b3820)); g.fillRect(0, 0, w, h); for (int k = 0; k < 260; k++) { int y = r.nextInt(h); g.setColor(new Color(0x2a, 0x16, 0x0a, 20 + r.nextInt(50))); Path2D p = new Path2D.Double(); p.moveTo(0, y); p.curveTo(w * 0.3, y + r.nextInt(18) - 9, w * 0.6, y + r.nextInt(18) - 9, w, y + r.nextInt(12) - 6); g.draw(p); }
        g.setColor(new Color(0xb9a888)); g.fillRoundRect(26, 26, w - 52, h - 52, 30, 30); g.setColor(new Color(0x1b1916)); g.fillRoundRect(34, 34, 558, h - 68, 60, 60); g.setColor(new Color(0x2c2824)); g.fillRoundRect(606, 40, 158, h - 80, 16, 16); g.setColor(new Color(0x0c0b0a)); for (int k = 0; k < 9; k++) g.fillRoundRect(622, 392 + k * 17, 126, 8, 6, 6);
        g.setColor(new Color(0xd8c9a4)); g.setFont(new Font(Font.SERIF, Font.ITALIC | Font.BOLD, 26)); g.drawString("Triton", 644, 380); g.dispose(); return i;
    }

    // ---- teletext: 40 characters by 24 lines, eight colours, pictures made of blocks

    private static final Color[] INK = { Color.BLACK, new Color(0xff2020), new Color(0x20ff20), new Color(0xffff20), new Color(0x3040ff), new Color(0xff30ff), new Color(0x20ffff), Color.WHITE };
    static final int TW = 640, TH = 480;
    private static final String[] FISH = { "......##............", ".....####......##...", "...########...###...", "..###########.###...", ".##.#############...", "#################...", ".################...", "..###########.###...", "...########...###...", ".....####......##..." };

    private static void line(Graphics2D g, int row, int col, int ink, String s) { g.setColor(INK[ink]); for (int k = 0; k < s.length() && col + k < 40; k++) g.drawString(s.substring(k, k + 1), (col + k) * 16 + 1, row * 20 + 16); }
    private static void bar(Graphics2D g, int row, int rows, int ink) { g.setColor(INK[ink]); g.fillRect(0, row * 20, TW, rows * 20); }
    private static void blocks(Graphics2D g, int row, int col, int ink, String[] p, boolean back) { g.setColor(INK[ink]); for (int y = 0; y < p.length; y++) for (int x = 0; x < p[y].length(); x++) if (p[y].charAt(back ? p[y].length() - 1 - x : x) == '#') g.fillRect(col * 16 + x * 8, row * 20 + y * 7, 7, 6); }

    /** The page that is on the screen. It tells the truth about the tank, and it stays calm: one page for each television, nothing on it jumps. */
    static void teletext(BufferedImage i, Reef reef) {
        Graphics2D g = i.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF); g.setColor(Color.BLACK); g.fillRect(0, 0, TW, TH); g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        int[] number = { 100, 101, 150, 200, 888 }; int p = Math.floorMod(reef.page, number.length); double h = reef.hourNow(); String clock = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE dd MMM", Locale.ENGLISH)) + String.format(Locale.ROOT, " %02d:%02d", (int) h, (int) (h * 60) % 60);
        line(g, 0, 1, 7, "P" + number[p]); line(g, 0, 7, 6, "REEFTEXT"); line(g, 0, 20, 3, clock);
        switch (p) {
            case 0 -> { bar(g, 2, 3, 4); g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 54)); g.setColor(INK[3]); g.drawString("AQUARIUM", 24, 87); g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20)); blocks(g, 6, 3, 1, FISH, true); blocks(g, 7, 16, 6, FISH, false); blocks(g, 9, 28, 3, FISH, true);
                String[] s = { "Who is at home ............. 101", "Lost and found ............. 150", "Light and water ............ 200", "Subtitles .................. 888" }; for (int k = 0; k < s.length; k++) line(g, 14 + k * 2, 3, k % 2 == 0 ? 7 : 6, s[k]); }
            case 1 -> { bar(g, 2, 2, 1); line(g, 2, 2, 7, "WHO IS AT HOME"); String[] n = { "Chromis", "Sardines", "Anthias", "Clownfish", "Garden eels", "Jellyfish", "Single fish" }; int[] c = { reef.shoals.get(0).fish.size(), reef.shoals.get(1).fish.size(), reef.shoals.get(2).fish.size(), reef.clowns.size(), reef.eels.size(), reef.medusas.size(), reef.loners.size() };
                for (int k = 0; k < n.length; k++) { line(g, 5 + 2 * k, 2, 6, n[k]); line(g, 5 + 2 * k, 16, 3, String.format("%4d", c[k])); g.setColor(INK[2]); g.fillRect(21 * 16, (5 + 2 * k) * 20 + 4, Math.max(4, Math.min(280, c[k] * 8 / 5)), 12); } line(g, 20, 2, 7, "Crab: one. It knows."); }
            case 2 -> { bar(g, 2, 2, 5); line(g, 2, 2, 7, "LOST AND FOUND"); String[] s = { "1 cassette, C90, tape a bit loose", "1 record, now swims by itself", "12 floppy disks, one says backup", "1 tape head, still polished", "1 bottle with a note, unread", "1 television (you are watching it)" }; for (int k = 0; k < s.length; k++) line(g, 5 + 2 * k, 2, k % 2 == 0 ? 3 : 7, s[k]); line(g, 19, 2, 2, "Please collect at the reef, left"); line(g, 20, 2, 2, "of the large coral."); }
            case 3 -> { bar(g, 2, 2, 2); line(g, 2, 2, 0, "LIGHT AND WATER"); line(g, 6, 2, 6, "Daylight"); g.setColor(INK[3]); g.fillRect(14 * 16, 124, (int) (reef.daylight() * 320), 14); line(g, 8, 2, 6, "Music"); line(g, 8, 14, 5, reef.listening() ? "yes, slightly wet" : "none"); line(g, 11, 2, 7, "Visibility   30 m"); line(g, 13, 2, 7, "Depth        8 m"); line(g, 15, 2, 7, reef.daylight() < 0.1 ? "Outlook      dark, with jellyfish" : reef.twilight() > 0.4 ? "Outlook      golden" : "Outlook      blue"); line(g, 19, 2, 3, "Rain is not expected to matter."); }
            default -> { line(g, 18, 9, 7, reef.listening() ? "[music, slightly wet]" : "[a fish looks at you]"); }
        }
        int[] tab = { 1, 2, 3, 6 }; String[] s = { "Home", "Lost", "Water", "Subs" }; for (int k = 0; k < 4; k++) { g.setColor(INK[tab[k]]); g.fillRect(k * 160, 23 * 20, 160, 20); line(g, 23, k * 10 + 2, 0, s[k]); } g.dispose();
    }
}
