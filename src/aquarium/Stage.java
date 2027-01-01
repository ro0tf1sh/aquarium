package aquarium;

import static org.lwjgl.opengl.GL33.*;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.BufferUtils;

/** Draws the reef with the graphics card. */
final class Stage {
    /** A shape on the card together with the buffer for its copies. */
    private static final class Model {
        final int vao, vbo, ebo, copies, count; final int numbers; int room;

        Model(Mesh m, int numbers) {
            this.numbers = numbers; count = m.indices; vao = glGenVertexArrays(); glBindVertexArray(vao);
            vbo = glGenBuffers(); glBindBuffer(GL_ARRAY_BUFFER, vbo); FloatBuffer b = BufferUtils.createFloatBuffer(m.points * Mesh.STRIDE).put(m.v, 0, m.points * Mesh.STRIDE).flip(); glBufferData(GL_ARRAY_BUFFER, b, GL_STATIC_DRAW);
            ebo = glGenBuffers(); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo); glBufferData(GL_ELEMENT_ARRAY_BUFFER, BufferUtils.createIntBuffer(m.indices).put(m.idx, 0, m.indices).flip(), GL_STATIC_DRAW);
            int[] size = { 3, 3, 4, 2 }; for (int i = 0, o = 0; i < 4; o += size[i++]) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, size[i], GL_FLOAT, false, Mesh.STRIDE * 4, o * 4L); }
            copies = numbers > 0 ? glGenBuffers() : 0;
            if (numbers > 0) { glBindBuffer(GL_ARRAY_BUFFER, copies); for (int i = 0; i < numbers / 4; i++) { glEnableVertexAttribArray(4 + i); glVertexAttribPointer(4 + i, 4, GL_FLOAT, false, numbers * 4, i * 16L); glVertexAttribDivisor(4 + i, 1); } }
        }

        void draw() { glBindVertexArray(vao); glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_INT, 0); }

        void draw(FloatBuffer b, int n) {
            if (n == 0) return;
            glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, copies); glBufferData(GL_ARRAY_BUFFER, b, GL_STREAM_DRAW); glDrawElementsInstanced(GL_TRIANGLES, count, GL_UNSIGNED_INT, 0, n);
        }
    }

    private static final int NET = 384, GRID = 200;
    private final Reef reef;
    private final int frameBlock, empty;
    private final Shader wave, net, ground, still, water, rays, shrink, widen, finish, life, find, ribbon, medusa, dust, drop;
    private final Map<Object, Model> bodies = new HashMap<>();
    private final Map<String, Integer> prints = new HashMap<>();
    private final BufferedImage page = new BufferedImage(Labels.TW, Labels.TH, BufferedImage.TYPE_INT_RGB); private int screenPicture; private double pageT = -99;
    private final Layer noise, slope, waves, light;
    private final Model rock, floor;
    private final List<Model> growth = new ArrayList<>(), distant = new ArrayList<>();
    final Timing timing = new Timing("waves", "growth", "ground", "life", "water", "clear", "finish");
    private FloatBuffer batch = BufferUtils.createFloatBuffer(1 << 16);

    // pictures that depend on the size of the window
    private int w, h, samples = Integer.getInteger("aquarium.samples", 4), many, manyColour, manyDepth; private Layer scene, shafts, shafts2; private final List<Layer> glare = new ArrayList<>(), back = new ArrayList<>();

    Stage(Reef reef) {
        this.reef = reef;
        empty = glGenVertexArrays(); frameBlock = glGenBuffers(); glBindBuffer(GL_UNIFORM_BUFFER, frameBlock); glBufferData(GL_UNIFORM_BUFFER, 1024, GL_STREAM_DRAW); glBindBufferBase(GL_UNIFORM_BUFFER, 0, frameBlock);
        wave = new Shader("screen.vert", "wave.frag", false); net = new Shader("net.vert", "net.frag", false); ground = new Shader("ground.vert", "ground.frag", true); still = new Shader("static.vert", "static.frag", true);
        water = new Shader("screen.vert", "water.frag", true); rays = new Shader("screen.vert", "rays.frag", true); shrink = new Shader("screen.vert", "shrink.frag", false); widen = new Shader("screen.vert", "widen.frag", false); finish = new Shader("screen.vert", "finish.frag", true);
        life = new Shader("life.vert", "life.frag", true); find = new Shader("find.vert", "find.frag", true); ribbon = new Shader("ribbon.vert", "ribbon.frag", true); medusa = new Shader("medusa.vert", "medusa.frag", true); dust = new Shader("dust.vert", "dust.frag", true); drop = new Shader("drop.vert", "drop.frag", true);
        waves = new Layer(256, 256, GL_RGBA16F, GL_LINEAR_MIPMAP_LINEAR, true, false); light = new Layer(NET, NET, GL_R16F, GL_LINEAR_MIPMAP_LINEAR, true, false);
        noise = new Layer(1024, 1024, GL_RGBA8, GL_LINEAR_MIPMAP_LINEAR, true, false);
        noise.target(); new Shader("screen.vert", "noise.frag", false).use(); screen(); noise.steps(0);
        glTexParameterf(GL_TEXTURE_2D, 0x84FE /* sharper at flat angles */, 4f); glGetError();
        slope = new Layer(1024, 1024, GL_RGBA16F, GL_LINEAR_MIPMAP_LINEAR, true, false); slope.target(); noise.read(3); new Shader("screen.vert", "slope.frag", false).use().set("uFrom", 3).set("uPoint", 1 / 1024.0); screen(); slope.steps(8);
        rock = new Model(reef.rock, 0); floor = new Model(reef.floor, 0);
        for (Growth.Kind k : reef.growth.kinds) { growth.add(new Model(k.mesh, Growth.COPY)); distant.add(new Model(k.far, Growth.COPY)); }
    }

    private void screen() { glBindVertexArray(empty); glDrawArrays(GL_TRIANGLES, 0, 3); }

    private void size(int nw, int nh) {
        if (nw == w && nh == h) return;
        if (many != 0) { glDeleteFramebuffers(many); glDeleteRenderbuffers(manyColour); glDeleteRenderbuffers(manyDepth); scene.delete(); shafts.delete(); shafts2.delete(); glare.forEach(Layer::delete); back.forEach(Layer::delete); glare.clear(); back.clear(); }
        w = nw; h = nh;
        many = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, many);
        manyColour = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, manyColour); glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_R11F_G11F_B10F, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, manyColour);
        manyDepth = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, manyDepth); glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH_COMPONENT24, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, manyDepth);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("the card refuses smooth edges at " + w + "x" + h);
        scene = new Layer(w, h, GL_R11F_G11F_B10F, GL_LINEAR, false, true);
        shafts = new Layer(Math.max(1, w / 4), Math.max(1, h / 4), GL_R11F_G11F_B10F, GL_LINEAR, false, false); shafts2 = new Layer(shafts.w, shafts.h, GL_R11F_G11F_B10F, GL_LINEAR, false, false);
        for (int i = 0, a = w / 2, b = h / 2; i < 6 && a > 4 && b > 4; i++, a /= 2, b /= 2) { glare.add(new Layer(a, b, GL_R11F_G11F_B10F, GL_LINEAR, false, false)); back.add(new Layer(a, b, GL_R11F_G11F_B10F, GL_LINEAR, false, false)); }
    }

    private static final double[] DARK = { 0, -100, 0, 0.001, 0, 0, 0 };

    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    private void moment() {
        Eye e = reef.eye; double day = reef.daylight(), low = reef.twilight(), night = Math.max(0, 1 - day * 2.2), beat = reef.hop; FloatBuffer f = BufferUtils.createFloatBuffer(256);
        double[] s = Ground.SUN; f.put(e.view()); f.put(four(e.x, e.y, e.z, reef.t)).put(four(s[0], s[1], s[2], day));
        // sunlight by day, amber while the sun stands low, a trace of moon at night
        double k = (0.10 + 4.4 * Math.pow(day, 0.8)) * (1 + 0.22 * beat);
        f.put(four(mix(mix(0.45, 1.0, day), 1.25, low) * k, mix(mix(0.72, 0.96, day), 0.74, low) * k, mix(mix(1.15, 0.84, day), 0.42, low) * k, 0.95));
        double a = mix(0.035, 0.42, day); f.put(four(mix(0.30, 0.50, day) * a + 0.20 * low * a, 0.86 * a, mix(1.25, 1.12, day) * a, 0)).put(four(mix(0.15, 0.30, day) * a * 0.6, 0.34 * a * 0.6, 0.36 * a * 0.6, 0));
        double b = mix(0.028, 1, Math.pow(day, 1.1));
        f.put(four(mix(0.075, 0.62, low * 0.85) * b, mix(0.34, 0.30, low) * b, mix(mix(0.9, 0.56, day), 0.40, low) * b, 0)).put(four(mix(0.012, 0.06, low) * b, mix(0.082, 0.085, low) * b, mix(mix(0.50, 0.225, day), 0.20, low) * b, 0)).put(four(0.006 * b, 0.030 * b, mix(0.24, 0.095, day) * b, 0));
        f.put(four(0.075, 0.024, 0.017, Ground.SURFACE)).put(four(night, reef.groove, reef.hop, low));
        f.put(four(e.right[0], e.right[1], e.right[2], e.wide)).put(four(e.up[0], e.up[1], e.up[2], e.high)).put(four(e.ahead[0], e.ahead[1], e.ahead[2], 2 * e.high / h));
        for (int i = 0; i < 8; i++) { double[] l = i < reef.lamps.size() ? reef.lamps.get(i) : DARK; f.put(four(l[0], l[1], l[2], l[3])).put(four(l[4], l[5], l[6], 0)); }
        f.flip(); glBindBuffer(GL_UNIFORM_BUFFER, frameBlock); glBufferSubData(GL_UNIFORM_BUFFER, 0, f);
    }

    private static float[] four(double a, double b, double c, double d) { return new float[] { (float) a, (float) b, (float) c, (float) d }; }

    private FloatBuffer room(int numbers) { if (batch.capacity() < numbers) batch = BufferUtils.createFloatBuffer(numbers * 2); return batch.clear(); }

    /** Draws the picture of this moment into the given target, ow by oh points large; scale: how finely it is worked out. */
    void draw(int target, int ow, int oh, double scale) {
        size(Math.max(64, (int) Math.round(ow * scale)), Math.max(64, (int) Math.round(oh * scale))); moment(); Eye eye = reef.eye;
        glDisable(GL_BLEND); glDisable(GL_DEPTH_TEST); glDepthMask(true);

        // the waves, and the light they throw down
        timing.begin(); timing.next();
        waves.target(); wave.use().set("uTime", reef.t); screen(); waves.steps(2);
        light.target(); glClearColor(0, 0, 0, 0); glClear(GL_COLOR_BUFFER_BIT); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE);
        net.use().set("uSide", GRID); glBindVertexArray(empty); glDrawArrays(GL_TRIANGLES, 0, GRID * GRID * 6); glDisable(GL_BLEND); light.steps(1); noise.read(0); slope.read(8);

        // everything solid
        glBindFramebuffer(GL_FRAMEBUFFER, many); glViewport(0, 0, w, h); glEnable(GL_MULTISAMPLE); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glClear(GL_DEPTH_BUFFER_BIT);
        timing.next(); still.use();
        for (int i = 0; i < growth.size(); i++) {
            Growth.Kind k = reef.growth.kinds.get(i);
            // what looks small gets its simpler twin
            for (int pass = 0; pass < 2; pass++) {
                FloatBuffer b = room(k.copies * Growth.COPY); int n = 0;
                for (int c = 0; c < k.copies; c++) {
                    int o = c * Growth.COPY; float[] q = k.copy; double s = q[o + 3]; boolean tall = k.sway > 2, small = s * (tall ? 2.2 : 1) < 0.075 * eye.deep(q[o], q[o + 1], q[o + 2]);
                    if (small == (pass == 1) && eye.sees(q[o], q[o + 1] + (tall ? 2.3 * s : 0), q[o + 2], tall ? 3.2 * s : 1.5 * s)) { b.put(q, o, Growth.COPY); n++; }
                }
                (pass == 0 ? growth : distant).get(i).draw(b.flip(), n);
            }
        }
        timing.next(); ground.use(); rock.draw(); floor.draw();
        timing.next(); glEnable(GL_SAMPLE_ALPHA_TO_COVERAGE); living(); glDisable(GL_SAMPLE_ALPHA_TO_COVERAGE);
        timing.next(); water.use(); screen();
        timing.next(); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false); clear(); glDepthMask(true); glDisable(GL_BLEND);

        timing.next();
        // out of the smooth picture into plain ones that can be read
        glBindFramebuffer(GL_READ_FRAMEBUFFER, many); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, scene.frame);
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT, GL_NEAREST); glDisable(GL_DEPTH_TEST);
        shafts.target(); scene.readDepth(3); rays.use().set("uDepth", 3).set("uRange", Eye.NEAR, Eye.FAR); screen();
        shafts2.target(); shafts.read(3); widen.use().set("uFrom", 3).set("uPoint", 1.0 / shafts.w, 1.0 / shafts.h).set("uGain", 1.0); screen();
        shafts.target(); shafts2.read(3); widen.set("uPoint", 2.0 / shafts.w, 2.0 / shafts.h); screen();

        // glare: ever smaller pictures, then back up again
        shrink.use().set("uFrom", 3); Layer from = scene;
        for (int i = 0; i < glare.size(); i++) { Layer to = glare.get(i); to.target(); from.read(3); shrink.set("uPoint", 1.0 / from.w, 1.0 / from.h).set("uFirst", i == 0 ? 1.0 : 0.0); screen(); from = to; }
        widen.use().set("uGain", 1.0); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE); int last = glare.size() - 1; from = glare.get(last);
        for (int i = last - 1; i >= 0; i--) {
            Layer to = back.get(i); to.target(); glDisable(GL_BLEND); glare.get(i).read(3); widen.set("uPoint", 1.0 / to.w, 1.0 / to.h).set("uGain", 0.5); screen();
            glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE); from.read(3); widen.set("uPoint", 1.0 / from.w, 1.0 / from.h).set("uGain", 0.62); screen(); from = to;
        }
        glDisable(GL_BLEND);

        glBindFramebuffer(GL_FRAMEBUFFER, target); glViewport(0, 0, ow, oh); scene.read(3); scene.readDepth(4); shafts.read(5); from.read(6); glare.get(Math.min(1, last)).read(7);
        finish.use().set("uScene", 3).set("uDepth", 4).set("uRays", 5).set("uGlare", 6).set("uSoft", 7).set("uRange", Eye.NEAR, Eye.FAR).set("uExposure", 0.62); screen(); timing.next();
    }

    private Model body(Object key, int numbers, java.util.function.Supplier<Mesh> make) { return bodies.computeIfAbsent(key, k -> new Model(make.get(), numbers)); }

    /** Everything that lives and is solid, and the finds. */
    private void living() {
        life.use();
        for (Reef.Shoal s : reef.shoals) fish(s.breed, s.fish, s.breed == Breed.SILVER ? 0.34 : 0.45);
        fish(Breed.CLOWN, reef.clowns, 1); fish(Breed.PREY, reef.prey, 1);
        for (int i = 0; i < reef.loners.size(); i++) { Breed b = reef.loners.get(i).breed; if (i > 0 && reef.loners.get(i - 1).breed == b) continue; List<Fish> l = new ArrayList<>(); for (Fish f : reef.loners) if (f.breed == b) l.add(f); fish(b, l, 1); }
        FloatBuffer b = room(16 * reef.eels.size());
        for (double[] e : reef.eels) { double h = 0.50 + 0.18 * e[4]; b.put(four(e[0], e[1] - h * 1.05 * (1 - e[3]) - 0.02, e[2], h)).put(four(Math.cos(e[4] * 1.6 - 0.8), 0, Math.sin(e[4] * 1.6 - 0.8), reef.t * 1.1)).put(four(0, 0, 1, e[4])).put(four(1, 1, 1, 1)); }
        life.set("uLook", 23).set("uMode", 5).set("uScales", 0.0); body("eel", 16, Forms::eel).draw(b.flip(), reef.eels.size());
        Crawler c = reef.crab; life("crab", 22, 4, new float[] { (float) c.x, (float) c.y, (float) c.z, (float) Crawler.SIZE, (float) Math.cos(c.heading), 0, (float) Math.sin(c.heading), (float) (reef.t * 9), (float) c.alarm, 0, (float) c.walk, 0.4f, 1, 1, 1, 1 });
        for (Guest g : reef.visitors) if (!(g instanceof Guest.Floats)) g.show(this);
    }

    private void fish(Breed breed, List<Fish> l, double fine) {
        FloatBuffer b = room(16 * l.size()); int n = 0;
        for (Fish f : l) if (reef.eye.sees(f.x, f.y, f.z, f.size)) { b.put(four(f.x, f.y + reef.hop * (0.06 + 0.10 * f.chance), f.z, f.size)).put(four(f.fx, f.fy, f.fz, f.phase)).put(four(f.bend + reef.hop * (f.chance < 0.5 ? -0.5 : 0.5) * reef.side, f.roll + reef.hop * 0.30 * reef.side, f.beat, f.chance)).put(four(0.9 + 0.2 * f.chance, 0.9 + 0.2 * (f.chance * 7 % 1), 0.9 + 0.2 * (f.chance * 13 % 1), 0.25 + 0.75 * f.sun)); n++; }
        life.set("uLook", breed.look()).set("uMode", 0).set("uSupple", breed.supple()).set("uScales", breed.scales()); body(breed, 16, () -> breed.mesh(fine)).draw(b.flip(), n);
    }

    /** One single creature; the sixteen numbers are those of life.vert. */
    void life(Object who, int look, int mode, float[] copy) {
        life.use().set("uLook", look).set("uMode", mode).set("uSupple", who instanceof Breed q ? q.supple() : 1).set("uScales", 0.0);
        body(who, 16, () -> who instanceof Breed q ? q.mesh(1.5) : switch ((String) who) { case "turtle" -> Forms.turtle(); case "record" -> Forms.record(); default -> Forms.crab(); }).draw(room(16).put(copy).flip(), 1);
    }

    /** One find: its place, size, how it is turned (around y, x, z), colour, sunlight, turn of its reels and brightness of its screen. */
    void find(String name, int kind, double x, double y, double z, double size, double ry, double rx, double rz, double[] tint, double sun, double reel, double power) {
        double a = Math.cos(ry), b = Math.sin(ry), c = Math.cos(rx), d = Math.sin(rx), e = Math.cos(rz), f = Math.sin(rz);
        float[] m = { (float) (a * e + b * d * f), (float) (c * f), (float) (-b * e + a * d * f), (float) (-a * f + b * d * e), (float) (c * e), (float) (b * f + a * d * e), (float) (b * c), (float) -d, (float) (a * c) };
        if (kind == 1 && power > 0) television(); glActiveTexture(GL_TEXTURE3); glBindTexture(GL_TEXTURE_2D, kind < 3 ? prints.computeIfAbsent(name, k -> picture(switch (kind) { case 0 -> Labels.cassette(); case 1 -> Labels.television(); default -> Labels.floppy(); })) : 0); glActiveTexture(GL_TEXTURE4); glBindTexture(GL_TEXTURE_2D, screenPicture);
        find.use().set("uPrint", 3).set("uScreen", 4).set("uKind", kind).set("uAt", x, y, z, size).set("uTurn", m).set("uTint", tint[0], tint[1], tint[2], 0.25 + 0.75 * sun).set("uReel", reel).set("uPower", power).set("uCells", Pix.on ? kind == 2 ? 18.0 : 42.0 : 0.0);
        Model one = body(name, 0, () -> switch (kind) { case 0 -> Forms.slab(1, 0.633, 0.13); case 1 -> Forms.television(); case 2 -> Forms.slab(1, 1, 0.05); case 3 -> Forms.tapehead(); default -> Forms.bottleInside(); }); one.draw();
        if (kind == 4) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false); body("glass", 0, Forms::bottle).draw(); glDepthMask(true); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); }
    }

    void ribbon(double[][] way, double width, double twist, double sun) {
        float[] v = new float[46 * 4]; for (int i = 0; i < 46; i++) for (int k = 0; k < 3; k++) v[4 * i + k] = (float) way[i][k];
        ribbon.use().way("uWay", v).set("uWidth", width).set("uTwist", twist).set("uSunlit", sun); glBindVertexArray(empty); glDrawArrays(GL_TRIANGLE_STRIP, 0, 92);
    }

    /** The page on the screen is drawn anew once a second; its clock shows minutes. */
    private void television() {
        if (Math.abs(reef.t - pageT) < 1) return;
        pageT = reef.t; Labels.teletext(page, reef); if (screenPicture != 0) glDeleteTextures(screenPicture); screenPicture = picture(page);
    }

    private static int picture(BufferedImage i) {
        int w = i.getWidth(), h = i.getHeight(); int[] p = i.getRGB(0, 0, w, h, null, 0, w); ByteBuffer b = BufferUtils.createByteBuffer(w * h * 4); for (int q : p) b.put((byte) (q >> 16)).put((byte) (q >> 8)).put((byte) q).put((byte) (q >>> 24)); b.flip();
        int t = glGenTextures(); glActiveTexture(GL_TEXTURE3); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, b); glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t;
    }

    /** Everything one can look through: dust, air, jellyfish, glass. */
    private void clear() {
        dust.use(); glBindVertexArray(empty); glDrawArrays(GL_TRIANGLES, 0, 1400 * 6);
        List<Reef.Medusa> l = new ArrayList<>(reef.medusas); Eye e = reef.eye; l.sort((a, b) -> Double.compare(e.deep(b.x, b.y, b.z), e.deep(a.x, a.y, a.z))); double night = Math.max(0, 1 - reef.daylight() * 2.2);
        for (Reef.Medusa m : l) { if (!e.sees(m.x, m.y - m.size, m.z, m.size * 3)) continue; medusa.use().set("uArms", m.kind); FloatBuffer b = room(16).put(four(m.x, m.y, m.z, m.size)).put(four(m.lean, m.vz, m.phase, m.chance)).put(four(m.tint[0], m.tint[1], m.tint[2], (0.10 + 0.38 * night) * (1 + 1.2 * reef.hop))).put(four(0, 0, 0, 0)).flip(); body(m.kind == 1 ? "arms" : "moon", 16, () -> Forms.medusa(m.kind == 1)).draw(b, 1); }
        for (Guest g : reef.visitors) if (g instanceof Guest.Floats) g.show(this);
        int n = reef.bubbles.size() + reef.food.size(); FloatBuffer b = room(8 * n);
        for (double[] q : reef.bubbles) b.put(four(q[0], q[1], q[2], q[3])).put(four(0, 0, 0, 0)); for (double[] q : reef.food) b.put(four(q[0], q[1], q[2], 0.006 + 0.005 * q[4])).put(four(0.75, 0.38 + 0.2 * q[4], 0.10, 1));
        drop.use(); body("drop", 8, Forms::card).draw(b.flip(), n);
    }

    /** Reads the picture back, for a file. */
    static BufferedImage read(int w, int h) {
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4); glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int i = ((h - 1 - y) * w + x) * 4; img.setRGB(x, y, (buf.get(i) & 255) << 16 | (buf.get(i + 1) & 255) << 8 | buf.get(i + 2) & 255); }
        return img;
    }
}
