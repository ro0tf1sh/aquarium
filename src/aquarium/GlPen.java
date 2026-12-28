package aquarium;

import static org.lwjgl.nanovg.NanoVG.*;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ImageObserver;
import java.awt.image.RenderedImage;
import java.awt.image.renderable.RenderableImage;
import java.nio.ByteBuffer;
import java.text.AttributedCharacterIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;

/**
 * Lets the scene, which is written against Graphics2D, be drawn by the graphics card.
 * Only the calls the scene really uses are carried out; everything else says so loudly.
 */
final class GlPen extends Graphics2D {
    private final long vg;
    private final NVGColor c1 = NVGColor.calloc(), c2 = NVGColor.calloc();
    private final NVGPaint np = NVGPaint.calloc();
    private final double[] seg = new double[6];
    private final List<Integer> textures = new ArrayList<>();
    private AffineTransform tx = new AffineTransform();
    private Paint paint = Color.BLACK;
    private BasicStroke stroke = new BasicStroke(1f);
    private Composite composite = AlphaComposite.SrcOver;
    private boolean nearest;
    /** Number of shapes sent since the counter was last cleared, for measuring. */
    int calls;

    GlPen(long vg) { this.vg = vg; }

    /** Call once per frame before drawing. */
    void begin() { tx = new AffineTransform(); paint = Color.BLACK; stroke = new BasicStroke(1f); composite = AlphaComposite.SrcOver; nvgGlobalAlpha(vg, 1f); }

    /** Call once per frame after the frame has been sent to the card. */
    void end() { for (int id : textures) nvgDeleteImage(vg, id); textures.clear(); }

    private static NVGColor set(NVGColor n, Color c) { return n.r(c.getRed() / 255f).g(c.getGreen() / 255f).b(c.getBlue() / 255f).a(c.getAlpha() / 255f); }

    private void applyTransform() {
        nvgResetTransform(vg);
        nvgTransform(vg, (float) tx.getScaleX(), (float) tx.getShearY(), (float) tx.getShearX(), (float) tx.getScaleY(), (float) tx.getTranslateX(), (float) tx.getTranslateY());
    }

    private void path(Shape s) {
        nvgBeginPath(vg);
        for (PathIterator it = s.getPathIterator(null); !it.isDone(); it.next()) {
            switch (it.currentSegment(seg)) {
                case PathIterator.SEG_MOVETO -> nvgMoveTo(vg, (float) seg[0], (float) seg[1]);
                case PathIterator.SEG_LINETO -> nvgLineTo(vg, (float) seg[0], (float) seg[1]);
                case PathIterator.SEG_QUADTO -> nvgQuadTo(vg, (float) seg[0], (float) seg[1], (float) seg[2], (float) seg[3]);
                case PathIterator.SEG_CUBICTO -> nvgBezierTo(vg, (float) seg[0], (float) seg[1], (float) seg[2], (float) seg[3], (float) seg[4], (float) seg[5]);
                default -> nvgClosePath(vg);
            }
        }
    }

    /** Turns the current paint into something the card understands. Returns true for a plain colour (left in c1). */
    private boolean preparePaint() {
        if (paint instanceof Color c) { set(c1, c); return true; }
        if (paint instanceof GradientPaint g) {
            nvgLinearGradient(vg, (float) g.getPoint1().getX(), (float) g.getPoint1().getY(), (float) g.getPoint2().getX(), (float) g.getPoint2().getY(), set(c1, g.getColor1()), set(c2, g.getColor2()), np);
        } else if (paint instanceof LinearGradientPaint g) {
            Color[] c = g.getColors(); Point2D a = g.getStartPoint(), b = g.getEndPoint();
            nvgLinearGradient(vg, (float) a.getX(), (float) a.getY(), (float) b.getX(), (float) b.getY(), set(c1, c[0]), set(c2, c[c.length - 1]), np);
        } else if (paint instanceof RadialGradientPaint g) {
            Color[] c = g.getColors(); float[] f = g.getFractions(); Point2D m = g.getCenterPoint();
            nvgRadialGradient(vg, (float) m.getX(), (float) m.getY(), g.getRadius() * f[0], g.getRadius() * f[f.length - 1], set(c1, c[0]), set(c2, c[c.length - 1]), np);
        } else throw new UnsupportedOperationException("paint " + paint.getClass().getName());
        return false;
    }

    @Override public void fill(Shape s) {
        calls++; applyTransform(); path(s);
        if (preparePaint()) nvgFillColor(vg, c1); else nvgFillPaint(vg, np);
        nvgFill(vg);
    }

    @Override public void draw(Shape s) {
        calls++; applyTransform(); path(s);
        if (preparePaint()) nvgStrokeColor(vg, c1); else nvgStrokePaint(vg, np);
        nvgStrokeWidth(vg, stroke.getLineWidth());
        nvgLineCap(vg, switch (stroke.getEndCap()) { case BasicStroke.CAP_ROUND -> NVG_ROUND; case BasicStroke.CAP_SQUARE -> NVG_SQUARE; default -> NVG_BUTT; });
        nvgLineJoin(vg, switch (stroke.getLineJoin()) { case BasicStroke.JOIN_ROUND -> NVG_ROUND; case BasicStroke.JOIN_BEVEL -> NVG_BEVEL; default -> NVG_MITER; });
        nvgStroke(vg);
    }

    /** Small prepared pictures (the finds in their coarse look) go to the card as a texture for this one frame. */
    @Override public boolean drawImage(Image img, AffineTransform xform, ImageObserver obs) {
        BufferedImage b = (BufferedImage) img; int w = b.getWidth(), h = b.getHeight();
        int[] argb = b.getRGB(0, 0, w, h, null, 0, w);
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int p : argb) buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        buf.flip();
        int id = nvgCreateImageRGBA(vg, w, h, nearest ? NVG_IMAGE_NEAREST : 0, buf); textures.add(id);
        AffineTransform keep = tx; tx = new AffineTransform(tx); tx.concatenate(xform); applyTransform(); tx = keep;
        nvgImagePattern(vg, 0, 0, w, h, 0, id, 1f, np);
        nvgBeginPath(vg); nvgRect(vg, 0, 0, w, h); nvgFillPaint(vg, np); nvgFill(vg);
        return true;
    }

    @Override public void setColor(Color c) { paint = c; }
    @Override public Color getColor() { return paint instanceof Color c ? c : Color.BLACK; }
    @Override public void setPaint(Paint p) { paint = p; }
    @Override public Paint getPaint() { return paint; }
    @Override public void setStroke(Stroke s) { stroke = (BasicStroke) s; }
    @Override public Stroke getStroke() { return stroke; }
    @Override public void setComposite(Composite c) { composite = c; nvgGlobalAlpha(vg, c instanceof AlphaComposite a ? a.getAlpha() : 1f); }
    @Override public Composite getComposite() { return composite; }
    @Override public void setRenderingHint(RenderingHints.Key k, Object v) { if (k == RenderingHints.KEY_INTERPOLATION) nearest = v == RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR; }
    @Override public void translate(int x, int y) { tx.translate(x, y); }
    @Override public void translate(double x, double y) { tx.translate(x, y); }
    @Override public void rotate(double a) { tx.rotate(a); }
    @Override public void rotate(double a, double x, double y) { tx.rotate(a, x, y); }
    @Override public void scale(double x, double y) { tx.scale(x, y); }
    @Override public void shear(double x, double y) { tx.shear(x, y); }
    @Override public void transform(AffineTransform t) { tx.concatenate(t); }
    @Override public void setTransform(AffineTransform t) { tx = new AffineTransform(t); }
    @Override public AffineTransform getTransform() { return new AffineTransform(tx); }
    @Override public void dispose() { }

    // ---- not used by the scene ------------------------------------------------------------
    private static UnsupportedOperationException no() { return new UnsupportedOperationException("not available when the graphics card draws"); }
    @Override public Graphics create() { throw no(); }
    @Override public Object getRenderingHint(RenderingHints.Key k) { return null; }
    @Override public void setRenderingHints(Map<?, ?> h) { }
    @Override public void addRenderingHints(Map<?, ?> h) { }
    @Override public RenderingHints getRenderingHints() { return new RenderingHints(null); }
    @Override public GraphicsConfiguration getDeviceConfiguration() { throw no(); }
    @Override public boolean drawImage(Image i, int x, int y, ImageObserver o) { throw no(); }
    @Override public boolean drawImage(Image i, int x, int y, int w, int h, ImageObserver o) { throw no(); }
    @Override public boolean drawImage(Image i, int x, int y, Color c, ImageObserver o) { throw no(); }
    @Override public boolean drawImage(Image i, int x, int y, int w, int h, Color c, ImageObserver o) { throw no(); }
    @Override public boolean drawImage(Image i, int a, int b, int c, int d, int e, int f, int g, int h, ImageObserver o) { throw no(); }
    @Override public boolean drawImage(Image i, int a, int b, int c, int d, int e, int f, int g, int h, Color k, ImageObserver o) { throw no(); }
    @Override public void drawImage(BufferedImage i, BufferedImageOp op, int x, int y) { throw no(); }
    @Override public void drawRenderedImage(RenderedImage i, AffineTransform t) { throw no(); }
    @Override public void drawRenderableImage(RenderableImage i, AffineTransform t) { throw no(); }
    @Override public void drawString(String s, int x, int y) { throw no(); }
    @Override public void drawString(String s, float x, float y) { throw no(); }
    @Override public void drawString(AttributedCharacterIterator i, int x, int y) { throw no(); }
    @Override public void drawString(AttributedCharacterIterator i, float x, float y) { throw no(); }
    @Override public void drawGlyphVector(GlyphVector g, float x, float y) { throw no(); }
    @Override public boolean hit(Rectangle r, Shape s, boolean onStroke) { throw no(); }
    @Override public void setBackground(Color c) { }
    @Override public Color getBackground() { return Color.BLACK; }
    @Override public void clip(Shape s) { throw no(); }
    @Override public FontRenderContext getFontRenderContext() { throw no(); }
    @Override public void setPaintMode() { }
    @Override public void setXORMode(Color c) { throw no(); }
    @Override public Font getFont() { throw no(); }
    @Override public void setFont(Font f) { }
    @Override public FontMetrics getFontMetrics(Font f) { throw no(); }
    @Override public Rectangle getClipBounds() { return null; }
    @Override public void clipRect(int x, int y, int w, int h) { throw no(); }
    @Override public void setClip(int x, int y, int w, int h) { throw no(); }
    @Override public Shape getClip() { return null; }
    @Override public void setClip(Shape s) { throw no(); }
    @Override public void copyArea(int x, int y, int w, int h, int dx, int dy) { throw no(); }
    @Override public void drawLine(int a, int b, int c, int d) { throw no(); }
    @Override public void fillRect(int x, int y, int w, int h) { throw no(); }
    @Override public void clearRect(int x, int y, int w, int h) { throw no(); }
    @Override public void drawRoundRect(int a, int b, int c, int d, int e, int f) { throw no(); }
    @Override public void fillRoundRect(int a, int b, int c, int d, int e, int f) { throw no(); }
    @Override public void drawOval(int x, int y, int w, int h) { throw no(); }
    @Override public void fillOval(int x, int y, int w, int h) { throw no(); }
    @Override public void drawArc(int a, int b, int c, int d, int e, int f) { throw no(); }
    @Override public void fillArc(int a, int b, int c, int d, int e, int f) { throw no(); }
    @Override public void drawPolyline(int[] x, int[] y, int n) { throw no(); }
    @Override public void drawPolygon(int[] x, int[] y, int n) { throw no(); }
    @Override public void fillPolygon(int[] x, int[] y, int n) { throw no(); }
}
