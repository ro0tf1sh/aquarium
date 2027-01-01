package aquarium;

import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Aquarium.
 *
 * Options: --cats (cat cinema: three bright fish join the others, dart about and flee from the pointer), --software (let the processor draw instead of the graphics card), --seed N, --hour H (0..24, default: local time), --fullscreen, --screen NAME (fullscreen on this screen, by name or number), --fps N (default 30),
 * --pace X (time between guests, 1 = often, 10 = rarely), --pixel (finds from another era as picture elements).
 * --summon name,name (guests that are there from the start). --snapshot FILE [--at SECONDS] [--size WxH] renders one frame without opening a window.
 *
 * --music lets the tank listen to what the computer plays and move with it; --day MINUTES lets a whole day pass in that time.
 *
 * Keys: F fullscreen, P pixel look for the finds, C cat cinema, M music on and off, 1 to 9 call a guest, Space pause, Esc or Q quit.
 */
public final class Main {
    private static java.util.prefs.Preferences prefs() { return java.util.prefs.Preferences.userNodeForPackage(Main.class); }

    private static boolean musicWanted() {
        try { return prefs().getBoolean("music", false); } catch (RuntimeException e) { return false; }
    }

    /** The key M: music on or off, and the choice is kept for the next start. */
    static void toggleMusic(Habitat tank) {
        boolean on = !tank.listening();
        tank.listen(on);
        try { prefs().putBoolean("music", on); } catch (RuntimeException e) { /* no place to keep it: it holds for this run */ }
    }

    private static void call(Habitat tank, String names) { for (String name : names.split(",")) if (!name.isEmpty()) tank.summon(name); }

    public static void main(String[] a) throws Exception {
        long seed = System.nanoTime(); double hour = -1, at = 20, pace = 1, day = 0; boolean full = false, software = false, cats = false, music = false; String shot = null, screen = null, summon = ""; int w = 1600, h = 900, fps = 30;
        for (int i = 0; i < a.length; i++) {
            switch (a[i]) {
                case "--seed" -> seed = Long.parseLong(a[++i]);
                case "--hour" -> hour = Double.parseDouble(a[++i]);
                case "--fullscreen" -> full = true;
                case "--screen" -> { screen = a[++i]; full = true; }
                case "--software" -> software = true;
                case "--cats" -> cats = true;
                case "--music" -> music = true;
                case "--day" -> day = Math.max(0, Double.parseDouble(a[++i])) * 60;
                case "--pixel" -> Pix.on = true;
                case "--fps" -> fps = Math.max(5, Math.min(120, Integer.parseInt(a[++i])));
                case "--pace" -> pace = Math.max(0.2, Double.parseDouble(a[++i]));
                case "--snapshot" -> shot = a[++i];
                case "--at" -> at = Double.parseDouble(a[++i]);
                case "--summon" -> summon = a[++i];
                case "--size" -> { String[] p = a[++i].split("x"); w = Integer.parseInt(p[0]); h = Integer.parseInt(p[1]); }
                default -> { System.err.println("unknown option " + a[i]); System.exit(2); }
            }
        }
        double ratio = w / (double) h; double[] set = { hour, pace, day }; boolean cat = cats;
        java.util.function.Consumer<Habitat> ready = t -> { t.hour = set[0]; t.pace = set[1]; t.cats = cat; t.dayLength = set[2]; t.aspect(ratio); };
        for (String name : summon.split(",")) if (!name.isEmpty() && !java.util.Arrays.asList(Habitat.GUESTS).contains(name)) { System.err.println("unknown guest " + name); System.exit(2); }
        if (!software) {
            // the labels of the finds are painted without any window of their own
            String before = System.getProperty("java.awt.headless");
            try {
                System.setProperty("java.awt.headless", "true"); Reef reef = new Reef(seed); ready.accept(reef); call(reef, summon);
                if (shot != null) { for (double t = 0; t < at; t += 1 / 30.0) reef.step(1 / 30.0); javax.imageio.ImageIO.write(Snapshot.take(reef, w, h), "png", new File(shot)); return; }
                // the key M is remembered: who switched the music on once has it the next time without asking again
                if (music || musicWanted()) reef.listen(true);
                new GlWindow().run(reef, w, h, full, screen, fps); reef.listen(false); return;
            } catch (RuntimeException | LinkageError e) {
                if (before == null) System.clearProperty("java.awt.headless"); else System.setProperty("java.awt.headless", before);
                System.err.println("graphics card not usable (" + e + "), drawing in software instead");
            }
        }
        Tank tank = new Tank(seed); ready.accept(tank); call(tank, summon);
        if (shot != null) {
            for (double t = 0; t < at; t += 1 / 60.0) tank.step(1 / 60.0);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics(); tank.paint(g, w, h); g.dispose();
            javax.imageio.ImageIO.write(img, "png", new File(shot));
            return;
        }
        if (music || musicWanted()) tank.listen(true);
        boolean startFull = full; int fw = w, fh = h, delay = 1000 / fps;
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Aquarium");
            long[] last = { System.nanoTime() }; boolean[] paused = { false };
            JPanel p = new JPanel() {
                // the panel is painted in device pixels, so the picture is as sharp as the screen allows
                @Override protected void paintComponent(Graphics g) { tank.paint((Graphics2D) g, getWidth(), getHeight()); }
            };
            p.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                @Override public void mouseMoved(java.awt.event.MouseEvent e) { tank.pawAt(e.getX(), e.getY(), p.getWidth(), p.getHeight()); }
                @Override public void mouseDragged(java.awt.event.MouseEvent e) { mouseMoved(e); }
            });
            p.setDoubleBuffered(true); p.setPreferredSize(new java.awt.Dimension(fw, fh));
            f.setContentPane(p); f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); f.pack(); f.setLocationRelativeTo(null);
            GraphicsDevice dev = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
            f.addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    int k = e.getKeyCode();
                    if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_Q) System.exit(0);
                    else if (k == KeyEvent.VK_F || k == KeyEvent.VK_F11) dev.setFullScreenWindow(dev.getFullScreenWindow() == f ? null : f);
                    else if (k == KeyEvent.VK_P) Pix.on = !Pix.on;
                    else if (k == KeyEvent.VK_C) tank.cats = !tank.cats;
                    else if (k == KeyEvent.VK_M) toggleMusic(tank);
                    else if (k == KeyEvent.VK_SPACE) paused[0] = !paused[0];
                    else if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_9) tank.summon(Tank.GUESTS[k - KeyEvent.VK_1]);
                }
            });
            f.setVisible(true);
            if (startFull) dev.setFullScreenWindow(f);
            new Timer(delay, e -> {
                long now = System.nanoTime(); double dt = Math.min(0.1, (now - last[0]) / 1e9); last[0] = now;
                // nothing is computed or drawn while nobody can see it
                if (paused[0] || !f.isShowing() || (f.getExtendedState() & Frame.ICONIFIED) != 0) return;
                tank.W = Tank.H * Math.max(1, p.getWidth()) / Math.max(1, p.getHeight());
                tank.step(dt); p.repaint();
            }).start();
        });
    }
}
