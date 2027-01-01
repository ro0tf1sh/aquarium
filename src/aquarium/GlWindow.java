package aquarium;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;

/** The window in which the graphics card draws the reef. */
final class GlWindow {
    private long window, screen;
    private boolean paused, fullscreen;
    private final int[] pos = new int[4];

    /** What the drawing needs from the card: OpenGL 3.3. */
    static void version() {
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
    }

    /** The screen with this name (as the desktop calls it, DP-1 for example) or this number; the first one if none is asked for. */
    private static long screen(String wanted) {
        PointerBuffer all = glfwGetMonitors(); if (wanted == null || all == null) return glfwGetPrimaryMonitor();
        StringBuilder there = new StringBuilder();
        for (int i = 0; i < all.limit(); i++) { String name = glfwGetMonitorName(all.get(i)); if (wanted.equalsIgnoreCase(name) || wanted.equals("" + (i + 1))) return all.get(i); there.append(i == 0 ? "" : ", ").append(i + 1).append(" = ").append(name); }
        System.err.println("unknown screen " + wanted + "; there are " + there); glfwTerminate(); System.exit(2); return NULL;
    }

    /** Runs until the window is closed. Throws if the card cannot be used, so the caller can fall back. */
    void run(Reef reef, int w, int h, boolean startFull, String wanted, int fps) {
        // ask the desktop itself for the title bar; the helper library for drawing one fails to start from Java
        glfwInitHint(GLFW_WAYLAND_LIBDECOR, GLFW_WAYLAND_DISABLE_LIBDECOR);
        Seen seen = null; Touch touch = null;
        if (!glfwInit()) throw new IllegalStateException("window system not available");
        screen = screen(wanted);
        try {
            version(); glfwWindowHint(GLFW_DEPTH_BITS, 0); glfwWindowHint(GLFW_STENCIL_BITS, 0);
            // in fullscreen the tank stays where it is when another window is clicked; by default it would minimise itself
            glfwWindowHint(GLFW_AUTO_ICONIFY, GLFW_FALSE);
            window = glfwCreateWindow(w, h, "Aquarium", NULL, NULL);
            if (window == NULL) throw new IllegalStateException("no window with OpenGL 3.3");
            glfwMakeContextCurrent(window); GL.createCapabilities();
            seen = Seen.of(window); Stage stage = new Stage(reef);
            GLFWVidMode mode = glfwGetVideoMode(screen);
            int rate = mode == null ? 60 : Math.max(30, mode.refreshRate());
            // Wayland never tears, and waiting for a hidden window would block the program
            glfwSwapInterval(fps >= rate && seen == null ? 1 : 0);
            glfwSetKeyCallback(window, (win, key, scan, action, mods) -> {
                if (action != GLFW_PRESS) return;
                if (key == GLFW_KEY_ESCAPE || key == GLFW_KEY_Q) glfwSetWindowShouldClose(win, true);
                else if (key == GLFW_KEY_F || key == GLFW_KEY_F11) toggleFullscreen();
                else if (key == GLFW_KEY_P) Pix.on = !Pix.on;
                else if (key == GLFW_KEY_C) reef.cats = !reef.cats;
                else if (key == GLFW_KEY_M) Main.toggleMusic(reef);
                else if (key == GLFW_KEY_SPACE) paused = !paused;
                else if (key >= GLFW_KEY_1 && key <= GLFW_KEY_9) reef.summon(Habitat.GUESTS[key - GLFW_KEY_1]);
            });
            // the pointer is the paw: a mouse, or a finger or a real paw on a touch screen
            int[] cw = new int[1], chh = new int[1]; double[] mx = new double[1], my = new double[1], moved = { glfwGetTime() };
            glfwSetCursorPosCallback(window, (win, cx, cy) -> { moved[0] = glfwGetTime(); glfwGetWindowSize(win, cw, chh); reef.pawAt(cx, cy, cw[0], chh[0]); });
            glfwSetMouseButtonCallback(window, (win, button, action, mods) -> { if (action == GLFW_PRESS && !reef.cats) { glfwGetCursorPos(win, mx, my); glfwGetWindowSize(win, cw, chh); reef.feed(mx[0], my[0], cw[0], chh[0]); } });
            touch = Touch.of(window, (x, y, down) -> { glfwGetWindowSize(window, cw, chh); reef.pawAt(x, y, cw[0], chh[0]); if (down && !reef.cats) reef.feed(x, y, cw[0], chh[0]); });
            if (startFull) toggleFullscreen();
            boolean debug = System.getenv("AQUARIUM_DEBUG") != null; int frames = 0; double mark = glfwGetTime(), life = 0, send = 0;
            if (debug) System.err.println("renderer: " + glGetString(GL_RENDERER) + " | " + glGetString(GL_VERSION));
            String shot = System.getenv("AQUARIUM_DEBUG_SHOT"); int drawn = 0;
            int[] ww = new int[1], wh = new int[1], fw = new int[1], fh = new int[1];
            double worst = 0; int late = 0; double last = glfwGetTime(), next = last, scale = 1, judged = last; boolean hidden = false;
            while (!glfwWindowShouldClose(window)) {
                // nothing is computed or drawn while nobody can see it
                if (paused || glfwGetWindowAttrib(window, GLFW_ICONIFIED) == GLFW_TRUE || glfwGetWindowAttrib(window, GLFW_VISIBLE) == GLFW_FALSE) {
                    rest(); last = next = glfwGetTime(); continue;
                }
                glfwPollEvents();
                if (touch != null) touch.hold();
                if (seen != null && seen.hidden()) { rest(); last = next = glfwGetTime(); continue; }
                double now = glfwGetTime(), dt = Math.min(0.1, now - last); worst = Math.max(worst, now - last); if (now - last > 1.5 / fps) late++; last = now;
                // the pointer disappears when it rests over the fullscreen picture
                boolean hide = fullscreen && now - moved[0] > 3; if (hide != hidden) { hidden = hide; glfwSetInputMode(window, GLFW_CURSOR, hide ? GLFW_CURSOR_HIDDEN : GLFW_CURSOR_NORMAL); }
                glfwGetWindowSize(window, ww, wh); glfwGetFramebufferSize(window, fw, fh);
                if (fw[0] <= 0 || fh[0] <= 0) { glfwWaitEventsTimeout(0.2); continue; }
                reef.aspect(fw[0] / (double) fh[0]); reef.step(dt); double t1 = glfwGetTime();
                stage.draw(0, fw[0], fh[0], scale);
                if (shot != null && ++drawn > Integer.getInteger("aquarium.debugFrames", 600)) { save(shot, fw[0], fh[0]); shot = null; }
                life += t1 - now; send += glfwGetTime() - t1;
                if (seen != null) seen.ask();
                glfwSwapBuffers(window);
                // a card that cannot keep up works the picture out a little coarser, one with room to spare finer again
                if (now - judged > 1.5 && stage.timing.all() > 0) {
                    double room = 1000.0 / fps, used = stage.timing.all(); judged = now;
                    if (used > room * 0.86 && scale > 0.5) scale = Math.max(0.5, scale - 0.1);
                    else if (scale < 1 && used * Math.pow((scale + 0.1) / scale, 2) < room * 0.66) scale = Math.min(1, scale + 0.1);
                }
                // keep the pace ourselves: every picture has its appointed time, so small delays do not add up
                next = Math.max(next + 1.0 / fps, glfwGetTime() - 0.5 / fps); double spare = next - glfwGetTime() - 0.0003;
                if (spare > 0) { try { Thread.sleep((long) (spare * 1000), (int) (spare * 1e9 % 1e6)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
                if (debug && ++frames == 90) { double n2 = glfwGetTime(); System.err.printf("%.1f frames per second, longest gap %.0f ms, %d late, life %.2f ms, sending %.2f ms, card %.1f ms at %.0f %%: %s%n", frames / (n2 - mark), worst * 1000, late, life / frames * 1000, send / frames * 1000, stage.timing.all(), scale * 100, stage.timing); frames = 0; worst = 0; late = 0; life = 0; send = 0; mark = n2; }
            }
        } finally {
            if (touch != null) touch.free();
            if (seen != null) seen.free();
            if (window != NULL) glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    /** For checking the picture the card produced: writes the frame just drawn to a file. */
    private static void save(String file, int w, int h) {
        try { javax.imageio.ImageIO.write(Stage.read(w, h), "png", new java.io.File(file)); } catch (java.io.IOException e) { System.err.println("could not write " + file + ": " + e.getMessage()); }
    }

    /** A tenth of a second of nothing. Waiting for an event instead would never rest: some desktops send a text input event for every one that is answered. */
    private static void rest() {
        try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        glfwPollEvents();
    }

    /** A screen can be unplugged while the tank runs. */
    private static boolean connected(long monitor) { PointerBuffer all = glfwGetMonitors(); for (int i = 0; all != null && i < all.limit(); i++) if (all.get(i) == monitor) return true; return false; }

    private void toggleFullscreen() {
        long monitor = connected(screen) ? screen : glfwGetPrimaryMonitor(); GLFWVidMode mode = glfwGetVideoMode(monitor);
        if (!fullscreen) {
            int[] a = new int[1], b = new int[1];
            glfwGetWindowPos(window, a, b); pos[0] = a[0]; pos[1] = b[0]; glfwGetWindowSize(window, a, b); pos[2] = a[0]; pos[3] = b[0];
            if (mode != null) glfwSetWindowMonitor(window, monitor, 0, 0, mode.width(), mode.height(), mode.refreshRate());
        } else glfwSetWindowMonitor(window, NULL, pos[0], pos[1], pos[2], pos[3], GLFW_DONT_CARE);
        fullscreen = !fullscreen;
    }
}
