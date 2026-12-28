package aquarium;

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
 * Aquarium. Options: --seed N, --hour H (0..24, default: local time), --fullscreen,
 * --snapshot FILE [--at SECONDS] [--size WxH] renders one frame without opening a window.
 * Keys: F fullscreen, P pixel look for the rare finds (also --pixel), W whale, K cassette, Esc or Q quit.
 */
public final class Main {
    public static void main(String[] a) throws Exception {
        long seed = System.nanoTime(); double hour = -1, at = 20; boolean full = false; String shot = null; int w = 1600, h = 900; String summon = ""; boolean pixel = false;
        for (int i = 0; i < a.length; i++) {
            switch (a[i]) {
                case "--seed" -> seed = Long.parseLong(a[++i]);
                case "--hour" -> hour = Double.parseDouble(a[++i]);
                case "--fullscreen" -> full = true;
                case "--pixel" -> pixel = true;
                case "--snapshot" -> shot = a[++i];
                case "--at" -> at = Double.parseDouble(a[++i]);
                case "--summon" -> summon = a[++i];
                case "--size" -> { String[] p = a[++i].split("x"); w = Integer.parseInt(p[0]); h = Integer.parseInt(p[1]); }
                default -> { System.err.println("unknown option " + a[i]); System.exit(2); }
            }
        }
        Tank tank = new Tank(seed); tank.hour = hour; Cassette.pixel = pixel;
        if (shot != null) {
            tank.W = Tank.H * w / h;
            if (summon.contains("w")) tank.summonWhale();
            if (summon.contains("k")) tank.summonCassette();
            for (double t = 0; t < at; t += 1 / 60.0) tank.step(1 / 60.0);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics(); tank.paint(g, w, h); g.dispose();
            javax.imageio.ImageIO.write(img, "png", new File(shot));
            return;
        }
        boolean startFull = full; int fw = w, fh = h;
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Aquarium");
            long[] last = { System.nanoTime() };
            JPanel p = new JPanel() {
                @Override protected void paintComponent(Graphics g) { tank.paint((Graphics2D) g, getWidth(), getHeight()); }
            };
            p.setDoubleBuffered(true); p.setPreferredSize(new java.awt.Dimension(fw, fh));
            f.setContentPane(p); f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); f.pack(); f.setLocationRelativeTo(null);
            GraphicsDevice dev = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
            f.addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_ESCAPE, KeyEvent.VK_Q -> System.exit(0);
                        case KeyEvent.VK_F, KeyEvent.VK_F11 -> dev.setFullScreenWindow(dev.getFullScreenWindow() == f ? null : f);
                        case KeyEvent.VK_P -> Cassette.pixel = !Cassette.pixel;
                        case KeyEvent.VK_W -> tank.summonWhale();
                        case KeyEvent.VK_K -> tank.summonCassette();
                        default -> { }
                    }
                }
            });
            f.setVisible(true);
            if (startFull) dev.setFullScreenWindow(f);
            new Timer(15, e -> {
                long now = System.nanoTime(); double dt = Math.min(0.05, (now - last[0]) / 1e9); last[0] = now;
                tank.W = Tank.H * Math.max(1, p.getWidth()) / Math.max(1, p.getHeight());
                tank.step(dt); p.repaint();
            }).start();
        });
    }
}
