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

/** Common ground for guests that drift straight through the picture. */
abstract class Drifter implements Visitor {
    double x, y, t; final double vx, y0, z, reach; boolean done;

    Drifter(Tank tank, double y, double speed, double z, double reach) {
        boolean right = tank.rnd.nextBoolean();
        this.vx = right ? speed : -speed; this.x = right ? -reach : tank.W + reach; this.y = this.y0 = y; this.z = z; this.reach = reach;
    }
    @Override public void step(double dt, Tank tank) { t += dt; x += vx * dt; if (x < -reach - 50 || x > tank.W + reach + 50) done = true; }
    @Override public boolean done() { return done; }
    @Override public double z() { return z; }
    int dir() { return vx >= 0 ? 1 : -1; }
}
