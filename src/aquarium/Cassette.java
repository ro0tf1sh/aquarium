package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** A compact cassette that sinks to the seabed while its tape unspools, rests, and is swallowed by the sand. */
final class Cassette {
    static final double Z = 0.3, W = 150 * (1 - 0.45 * Z), H = W * 0.63;
    double x, y, t, rest, alpha = 1, reel;
    final double x0, wobble;
    final double[] tx = new double[34], ty = new double[34];
    boolean landed, done;
    static boolean pixel;

    Cassette(double x, double wobble) {
        this.x0 = this.x = x; this.y = -H; this.wobble = wobble;
        for (int i = 0; i < tx.length; i++) { tx[i] = x; ty[i] = y - i * 12; }
    }

    double angle() { return landed ? 0.12 : Math.sin(t * 0.9 + wobble) * 0.28; }

    void step(double dt, double bed) {
        t += dt;
        if (!landed) {
            y += 30 * dt; x = x0 + Math.sin(t * 0.45 + wobble) * 60; reel += dt * 2.2;
            if (y >= bed - H * 0.42) { y = bed - H * 0.42; landed = true; }
        } else {
            rest += dt;
            if (rest > 22) { alpha = Math.max(0, alpha - dt * 0.25); y += 9 * dt; if (alpha == 0) done = true; }
        }
        // tape: a ribbon tied to the cassette, lifted by the water and waving
        tx[0] = x - Math.sin(angle()) * H * 0.4; ty[0] = y - Math.cos(angle()) * H * 0.4;
        for (int i = 1; i < tx.length; i++) {
            ty[i] -= (landed ? 14 : 26) * dt;
            tx[i] += Math.sin(t * 1.3 + i * 0.45 + wobble) * 16 * dt;
            double dx = tx[i] - tx[i - 1], dy = ty[i] - ty[i - 1], d = Math.max(1e-9, Math.hypot(dx, dy));
            tx[i] = tx[i - 1] + dx / d * 11; ty[i] = ty[i - 1] + dy / d * 11;
        }
    }

    void paint(Graphics2D g, Color water, double dim) {
        double f = Z * 0.65 + dim + 0.1;
        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) alpha));
        Path2D tape = new Path2D.Double(); tape.moveTo(tx[0], ty[0]);
        for (int i = 1; i < tx.length - 1; i++) tape.quadTo(tx[i], ty[i], (tx[i] + tx[i + 1]) / 2, (ty[i] + ty[i + 1]) / 2);
        g.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Tank.mix(new Color(0x4a2e1e), water, f * 0.6)); g.draw(tape);
        g.setStroke(new BasicStroke(1.4f)); g.setColor(Tank.mix(new Color(0x8a6a50), water, f)); g.draw(tape);

        AffineTransform at = g.getTransform();
        g.translate(x, y); g.rotate(angle());
        if (pixel) {
            // the find from another era keeps a coarse grid of picture elements
            int iw = 46, ih = (int) Math.round(iw * H / W);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(iw, ih, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D ig = img.createGraphics(); ig.translate(iw / 2.0, ih / 2.0); ig.scale(iw / (W + 2), iw / (W + 2)); body(ig, water, f); ig.dispose();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(img, new AffineTransform((W + 2) / iw, 0, 0, (W + 2) / iw, -W / 2 - 1, -(W + 2) / iw * ih / 2), null);
        } else body(g, water, f);
        g.setTransform(at);
        g.setComposite(old);
    }

    private void body(Graphics2D g, Color water, double f) {
        g.setColor(Tank.mix(new Color(0x2b2f36), water, f)); g.fill(new RoundRectangle2D.Double(-W / 2, -H / 2, W, H, 9, 9));
        g.setColor(Tank.mix(new Color(0xefe6cf), water, f)); g.fill(new RoundRectangle2D.Double(-W * 0.44, -H * 0.42, W * 0.88, H * 0.62, 6, 6));
        g.setColor(Tank.mix(new Color(0xe2703a), water, f)); g.fill(new java.awt.geom.Rectangle2D.Double(-W * 0.44, -H * 0.42 + H * 0.12, W * 0.88, H * 0.09));
        g.setColor(Tank.mix(new Color(0x14181d), water, f)); g.fill(new RoundRectangle2D.Double(-W * 0.27, -H * 0.16, W * 0.54, H * 0.3, 8, 8));
        for (int s = -1; s <= 1; s += 2) {
            double cx = s * W * 0.17, cy = -H * 0.01, r = H * 0.115;
            g.setColor(Tank.mix(new Color(0xf5f2ea), water, f)); g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setColor(Tank.mix(new Color(0x14181d), water, f)); g.setStroke(new BasicStroke(1.6f));
            for (int k = 0; k < 6; k++) {
                double a = reel * s + k * Math.PI / 3;
                g.draw(new Line2D.Double(cx + Math.cos(a) * r * 0.45, cy + Math.sin(a) * r * 0.45, cx + Math.cos(a) * r * 0.95, cy + Math.sin(a) * r * 0.95));
            }
        }
        Path2D foot = new Path2D.Double();
        foot.moveTo(-W * 0.3, H / 2); foot.lineTo(-W * 0.25, H * 0.27); foot.lineTo(W * 0.25, H * 0.27); foot.lineTo(W * 0.3, H / 2); foot.closePath();
        g.setColor(Tank.mix(new Color(0x1d2026), water, f)); g.fill(foot);
        g.setColor(Tank.mix(new Color(0x8b9099), water, f));
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2)
            g.fill(new Ellipse2D.Double(sx * W * 0.46 - 1.8, sy * H * 0.43 - 1.8, 3.6, 3.6));
    }
}
