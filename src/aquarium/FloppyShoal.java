package aquarium;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** A loose shoal of floppy disks. */
final class FloppyShoal extends Drifter {
    private static final Color[] CASE = { new Color(0x2a3a5c), new Color(0x1b1d22), new Color(0x6a3030), new Color(0x4d5560) };
    private final double[][] disk;

    FloppyShoal(Tank tank) {
        super(tank, 230 + tank.rnd.nextDouble() * 380, 46, 0.2 + tank.rnd.nextDouble() * 0.3, 420);
        disk = new double[9 + tank.rnd.nextInt(5)][];
        for (int i = 0; i < disk.length; i++) disk[i] = new double[] { tank.rnd.nextGaussian() * 130, tank.rnd.nextGaussian() * 70, tank.rnd.nextDouble() * 6, tank.rnd.nextInt(CASE.length), 0.8 + tank.rnd.nextDouble() * 0.4 };
    }

    @Override public void paint(Graphics2D g, Color water, double dim) {
        double f = Math.min(0.9, z * 0.7 + dim), s = 46 * (1 - 0.45 * z);
        for (double[] d : disk) {
            AffineTransform at = g.getTransform();
            g.translate(x + d[0] + Math.sin(t * 0.7 + d[2]) * 22, y + d[1] + Math.sin(t * 1.3 + d[2]) * 12);
            g.rotate(Math.sin(t * 1.3 + d[2] + 1.2) * 0.25 + dir() * 0.12);
            double w = s * d[4];
            Pix.draw(g, w + 2, w + 2, 16, gg -> {
                Path2D c = new Path2D.Double(); c.moveTo(-w / 2, -w / 2); c.lineTo(w / 2 - w * 0.12, -w / 2); c.lineTo(w / 2, -w / 2 + w * 0.12); c.lineTo(w / 2, w / 2); c.lineTo(-w / 2, w / 2); c.closePath();
                gg.setColor(Tank.mix(CASE[(int) d[3]], water, f)); gg.fill(c);
                gg.setColor(Tank.mix(new Color(0xb9c0c8), water, f)); gg.fill(new Rectangle2D.Double(-w * 0.28, -w / 2, w * 0.5, w * 0.34));
                gg.setColor(Tank.mix(CASE[(int) d[3]], water, f)); gg.fill(new Rectangle2D.Double(w * 0.02, -w * 0.46, w * 0.12, w * 0.26));
                gg.setColor(Tank.mix(new Color(0xe9e4d2), water, f)); gg.fill(new RoundRectangle2D.Double(-w * 0.38, w * 0.0, w * 0.76, w * 0.46, 2, 2));
            });
            g.setTransform(at);
        }
    }
}
