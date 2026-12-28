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

/** An old tube television that still shows a page of coloured text blocks and lights the water around it. */
final class Television extends Sinker {
    private static final Color[] INK = { new Color(0x00e5ff), new Color(0xffe600), new Color(0x35ff6b), new Color(0xff3df2), new Color(0xffffff), new Color(0xff4a3d) };
    private final long page;

    Television(double x, double wobble, long page) { super(x, wobble, 190, 150, 45, 52); this.page = page; }

    /** Brightness of the tube: it comes on after landing, glows calmly for a while, stutters three times and then stays dark for good. */
    private double power() {
        if (!landed) return 0;
        double r = rest;
        if (r < 1.2) return r / 1.2;
        if (r < 11) return 1;
        if (r < 11.5) return 0.15;
        if (r < 12.4) return 0.9;
        if (r < 12.8) return 0;
        if (r < 13.2) return 0.6;
        if (r < 14.0) return 0;
        if (r < 14.15) return 0.35;
        return 0;
    }

    @Override void behind(Graphics2D g, Color water, double f) {
        double p = power() * (0.94 + 0.06 * Math.sin(t * 1.3));
        if (p <= 0) return;
        float r = (float) (w * 2.4);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), r, new float[] { 0f, 1f }, new Color[] { new Color(0.35f, 0.9f, 1f, (float) (0.22 * p)), new Color(0.35f, 0.9f, 1f, 0f) }));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    @Override void body(Graphics2D g, Color water, double f) {
        double W = w, H = h, p = power();
        g.setColor(Tank.mix(new Color(0x3a2f26), water, f)); g.fill(new RoundRectangle2D.Double(-W / 2, -H / 2, W, H * 0.92, 14, 14));
        g.setColor(Tank.mix(new Color(0x1c1814), water, f));
        g.fill(new Rectangle2D.Double(-W * 0.38, H * 0.42, W * 0.12, H * 0.08)); g.fill(new Rectangle2D.Double(W * 0.26, H * 0.42, W * 0.12, H * 0.08));
        g.setStroke(new BasicStroke(2f)); g.draw(new Line2D.Double(-W * 0.1, -H / 2, -W * 0.3, -H * 0.82)); g.draw(new Line2D.Double(W * 0.02, -H / 2, W * 0.22, -H * 0.86));
        double sx = -W * 0.43, sy = -H * 0.42, sw = W * 0.66, sh = H * 0.74;
        g.setColor(Tank.mix(new Color(0x05090c), water, f * 0.5)); g.fill(new RoundRectangle2D.Double(sx, sy, sw, sh, 18, 18));
        if (p > 0) {
            java.util.Random r = new java.util.Random(page + (long) (t / 7));
            int cols = 20, rows = 11; double cw = sw * 0.9 / cols, ch = sh * 0.86 / rows, ox = sx + sw * 0.05, oy = sy + sh * 0.07;
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (p * 0.95)));
            for (int row = 0; row < rows; row++) {
                Color c = row == 0 ? INK[4] : INK[r.nextInt(INK.length)];
                int start = row == 0 ? 0 : r.nextInt(4), len = row == 0 ? cols : 5 + r.nextInt(cols - 6 - start);
                if (row > 1 && r.nextInt(5) == 0) continue;
                g.setColor(c);
                for (int col = start; col < start + len; col++) if (row == 0 || r.nextInt(6) != 0) g.fill(new Rectangle2D.Double(ox + col * cw, oy + row * ch, cw * 0.82, ch * 0.62));
            }
            g.setComposite(old);
        }
        g.setColor(Tank.mix(new Color(0x8b7d68), water, f));
        for (int k = 0; k < 3; k++) g.fill(new Ellipse2D.Double(W * 0.31, -H * 0.36 + k * H * 0.2, W * 0.1, W * 0.1));
    }
}
