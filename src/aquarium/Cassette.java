package aquarium;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** A compact cassette whose tape unspools while it sinks. */
final class Cassette extends Sinker {
    private final double[] tx = new double[34], ty = new double[34];
    private double reel;

    Cassette(double x, double wobble) { super(x, wobble, 150, 95, 22, 46); for (int i = 0; i < tx.length; i++) { tx[i] = x; ty[i] = y - i * 12; } }

    @Override public void step(double dt, Tank tank) {
        super.step(dt, tank);
        if (!landed) reel += dt * 2.2;
        tx[0] = x - Math.sin(angle()) * h * 0.4; ty[0] = y - Math.cos(angle()) * h * 0.4;
        for (int i = 1; i < tx.length; i++) {
            ty[i] -= (landed ? 14 : 26) * dt;
            tx[i] += Math.sin(t * 1.3 + i * 0.45 + wobble) * 16 * dt;
            double dx = tx[i] - tx[i - 1], dy = ty[i] - ty[i - 1], d = Math.max(1e-9, Math.hypot(dx, dy));
            tx[i] = tx[i - 1] + dx / d * 11; ty[i] = ty[i - 1] + dy / d * 11;
        }
    }

    @Override void behind(Graphics2D g, Color water, double f) {
        // the tape is a flat ribbon: it shows its face where it runs sideways and its edge where it turns
        Path2D tape = new Path2D.Double(); tape.moveTo(tx[0], ty[0]);
        for (int i = 1; i < tx.length - 1; i++) tape.quadTo(tx[i], ty[i], (tx[i] + tx[i + 1]) / 2, (ty[i] + ty[i + 1]) / 2);
        g.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Tank.mix(new Color(0x4a2e1e), water, f * 0.6)); g.draw(tape);
        g.setStroke(new BasicStroke(1.4f)); g.setColor(Tank.mix(new Color(0x8a6a50), water, f)); g.draw(tape);
    }

    @Override void body(Graphics2D g, Color water, double f) {
        double W = w, H = h;
        g.setColor(Tank.mix(new Color(0x2b2f36), water, f)); g.fill(new RoundRectangle2D.Double(-W / 2, -H / 2, W, H, 9, 9));
        g.setColor(Tank.mix(new Color(0xefe6cf), water, f)); g.fill(new RoundRectangle2D.Double(-W * 0.44, -H * 0.42, W * 0.88, H * 0.62, 6, 6));
        g.setColor(Tank.mix(new Color(0xe2703a), water, f)); g.fill(new Rectangle2D.Double(-W * 0.44, -H * 0.42 + H * 0.12, W * 0.88, H * 0.09));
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
