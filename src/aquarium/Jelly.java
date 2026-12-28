package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A softly glowing jellyfish that pulses its way through the dark. */
final class Jelly implements Drawable {
    double x, y, vx, r, phase, z; final Color tint;
    /** How strongly it glows: 1 by day, more at night and on a beat of the music. */
    double glow = 1;
    private java.awt.image.BufferedImage halo; private Color haloColor; private int haloGlow = -1;

    Jelly(double x, double y, double vx, double r, double z, double phase, Color tint) { this.x = x; this.y = y; this.vx = vx; this.r = r * (1 - 0.45 * z); this.z = z; this.phase = phase; this.tint = tint; }

    void step(double dt) {
        phase += dt * 1.1;
        double push = Math.max(0, Math.sin(phase));
        y += (7 - 26 * push * push) * dt; x += vx * dt;
    }

    @Override public double z() { return z; }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = z * 0.5, squeeze = Math.sin(phase), rw = r * (1 - 0.13 * squeeze), rh = r * (0.78 + 0.12 * squeeze);
        Color c = Tank.mix(tint, water, f);
        float cr = c.getRed() / 255f, cg = c.getGreen() / 255f, cb = c.getBlue() / 255f, a = (float) (1 - f);
        // in steps, so the prepared picture is not made anew in every frame
        int step = (int) Math.round(Math.max(1, Math.min(2.6, glow)) * 8); float shine = Math.min(0.6f, 0.22f * a * step / 8f);
        if (Tank.direct) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) (r * 3.2), new float[] { 0f, 1f }, new Color[] { new Color(cr, cg, cb, shine), new Color(cr, cg, cb, 0f) }));
            g.fill(new Ellipse2D.Double(x - r * 3.2, y - r * 3.2, r * 6.4, r * 6.4));
        } else {
            // the halo is painted once per size and copied from then on
            java.awt.geom.AffineTransform cur = g.getTransform();
            int rad = (int) Math.ceil(r * 3.2 * cur.getScaleX());
            if (halo == null || halo.getWidth() != 2 * rad || !c.equals(haloColor) || step != haloGlow) {
                haloColor = c; haloGlow = step;
                halo = g.getDeviceConfiguration().createCompatibleImage(2 * rad, 2 * rad, java.awt.Transparency.TRANSLUCENT);
                Graphics2D h = halo.createGraphics();
                h.setPaint(new RadialGradientPaint(new Point2D.Double(rad, rad), rad, new float[] { 0f, 1f }, new Color[] { new Color(cr, cg, cb, shine), new Color(cr, cg, cb, 0f) }));
                h.fill(new Ellipse2D.Double(0, 0, 2 * rad, 2 * rad)); h.dispose();
            }
            Point2D dev = cur.transform(new Point2D.Double(x, y), null);
            g.setTransform(new java.awt.geom.AffineTransform()); g.drawImage(halo, (int) Math.round(dev.getX()) - rad, (int) Math.round(dev.getY()) - rad, null); g.setTransform(cur);
        }
        g.setStroke(new BasicStroke((float) Math.max(0.6, r * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(cr, cg, cb, 0.45f * a));
        Path2D t = new Path2D.Double();
        for (int k = 0; k < 9; k++) {
            double ox = (k - 4) / 4.0 * rw * 0.85, len = r * (2.2 + 1.3 * Math.abs(Math.sin(k * 2.3)));
            t.moveTo(x + ox, y);
            for (int i = 1; i <= 12; i++) { double u = i / 12.0; t.lineTo(x + ox + Math.sin(phase * 1.2 - u * 5 + k) * r * 0.22 * u - vx * u * 1.5, y + u * len); }
        }
        g.draw(t);
        Path2D bell = new Path2D.Double(); bell.moveTo(x - rw, y);
        bell.curveTo(x - rw, y - rh * 1.35, x + rw, y - rh * 1.35, x + rw, y);
        for (int i = 0; i < 6; i++) { double x1 = x + rw - (i + 1) * rw / 3.0, xm = x + rw - (i + 0.5) * rw / 3.0; bell.quadTo(xm, y + r * 0.14, x1, y); }
        bell.closePath();
        g.setColor(new Color(cr * 0.5f + 0.5f, cg * 0.5f + 0.5f, cb * 0.5f + 0.5f, 0.40f * a)); g.fill(bell);
        g.setColor(new Color(1f, 1f, 1f, 0.22f * a)); g.fill(new Ellipse2D.Double(x - rw * 0.55, y - rh * 0.92, rw * 1.1, rh * 0.6));
        g.setColor(new Color(1f, 1f, 1f, 0.5f * a)); g.draw(bell);
    }
}
