package aquarium;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;

/** The window in which the graphics card draws the tank. */
final class GlWindow {
    private long window;
    private boolean paused, fullscreen;
    private final int[] pos = new int[4];

    /** Runs until the window is closed. Throws if the card cannot be used, so the caller can fall back. */
    void run(Tank tank, int w, int h, boolean startFull, int fps) {
        // ask the desktop itself for the title bar; the helper library for drawing one fails to start from Java
        glfwInitHint(GLFW_WAYLAND_LIBDECOR, GLFW_WAYLAND_DISABLE_LIBDECOR);
        if (!glfwInit()) throw new IllegalStateException("window system not available");
        try {
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 2);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
            glfwWindowHint(GLFW_STENCIL_BITS, 8);
            // in fullscreen the tank stays where it is when another window is clicked; by default it would minimise itself
            glfwWindowHint(GLFW_AUTO_ICONIFY, GLFW_FALSE);
            window = glfwCreateWindow(w, h, "Aquarium", NULL, NULL);
            if (window == NULL) throw new IllegalStateException("no window with OpenGL 3.2");
            glfwMakeContextCurrent(window); GL.createCapabilities();
            long vg = nvgCreate(NVG_ANTIALIAS);
            if (vg == NULL) throw new IllegalStateException("drawing layer could not start");
            GLFWVidMode mode = glfwGetVideoMode(glfwGetPrimaryMonitor());
            int rate = mode == null ? 60 : Math.max(30, mode.refreshRate());
            glfwSwapInterval(fps >= rate ? 1 : 0);
            glfwSetKeyCallback(window, (win, key, scan, action, mods) -> {
                if (action != GLFW_PRESS) return;
                if (key == GLFW_KEY_ESCAPE || key == GLFW_KEY_Q) glfwSetWindowShouldClose(win, true);
                else if (key == GLFW_KEY_F || key == GLFW_KEY_F11) toggleFullscreen();
                else if (key == GLFW_KEY_P) Pix.on = !Pix.on;
                else if (key == GLFW_KEY_C) tank.cats = !tank.cats;
                else if (key == GLFW_KEY_M) Main.toggleMusic(tank);
                else if (key == GLFW_KEY_SPACE) paused = !paused;
                else if (key >= GLFW_KEY_1 && key <= GLFW_KEY_9) tank.summon(Tank.GUESTS[key - GLFW_KEY_1]);
            });
            // the pointer is the paw: a mouse, a finger or a real paw on a touch screen
            int[] cw = new int[1], chh = new int[1];
            glfwSetCursorPosCallback(window, (win, cx, cy) -> { glfwGetWindowSize(win, cw, chh); tank.pawAt(cx, cy, cw[0], chh[0]); });
            if (startFull) toggleFullscreen();
            boolean debug = System.getenv("AQUARIUM_DEBUG") != null; int frames = 0; double mark = glfwGetTime(), work = 0, wPaint = 0, wSend = 0;
            if (debug) System.err.println("renderer: " + glGetString(GL_RENDERER) + " | " + glGetString(GL_VERSION));
            String shot = System.getenv("AQUARIUM_DEBUG_SHOT"); int drawn = 0;
            GlPen pen = new GlPen(vg);
            int[] ww = new int[1], wh = new int[1], fw = new int[1], fh = new int[1];
            double last = glfwGetTime();
            while (!glfwWindowShouldClose(window)) {
                // nothing is computed or drawn while nobody can see it
                if (paused || glfwGetWindowAttrib(window, GLFW_ICONIFIED) == GLFW_TRUE || glfwGetWindowAttrib(window, GLFW_VISIBLE) == GLFW_FALSE) {
                    glfwWaitEventsTimeout(0.5); last = glfwGetTime(); continue;
                }
                glfwPollEvents();
                double now = glfwGetTime(), dt = Math.min(0.1, now - last); last = now;
                glfwGetWindowSize(window, ww, wh); glfwGetFramebufferSize(window, fw, fh);
                if (ww[0] <= 0 || wh[0] <= 0) { glfwWaitEventsTimeout(0.2); continue; }
                tank.W = Tank.H * ww[0] / wh[0]; tank.step(dt);
                glViewport(0, 0, fw[0], fh[0]); glClearColor(0, 0, 0, 1); glClear(GL_COLOR_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
                nvgBeginFrame(vg, ww[0], wh[0], fw[0] / (float) ww[0]);        // drawn at the full resolution of the screen
                double t1 = glfwGetTime(); pen.begin(); tank.paint(pen, ww[0], wh[0]); double t2 = glfwGetTime();
                nvgEndFrame(vg); pen.end();
                if (shot != null && ++drawn > Integer.getInteger("aquarium.debugFrames", 600)) { save(shot, fw[0], fh[0]); shot = null; }
                work += glfwGetTime() - now; wPaint += t2 - t1; wSend += glfwGetTime() - t2;
                glfwSwapBuffers(window);
                // keep the pace ourselves as well: not every window system holds the frame back
                double spare = 1.0 / fps - (glfwGetTime() - now) - 0.0005;
                if (spare > 0) { try { Thread.sleep((long) (spare * 1000), (int) (spare * 1e9 % 1e6)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
                if (debug && ++frames == 120) { double n2 = glfwGetTime(); System.err.printf("%.1f frames per second, %.2f ms work per frame (scene %.2f, card %.2f, calls %d)%n", frames / (n2 - mark), work / frames * 1000, wPaint / frames * 1000, wSend / frames * 1000, pen.calls / frames); frames = 0; work = 0; wPaint = 0; wSend = 0; pen.calls = 0; mark = n2; }
            }
        } finally {
            if (window != NULL) glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    /** For checking the picture the card produced: writes the frame just drawn to a file. */
    private static void save(String file, int w, int h) {
        java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = ((h - 1 - y) * w + x) * 4;
            img.setRGB(x, y, (buf.get(i) & 255) << 16 | (buf.get(i + 1) & 255) << 8 | (buf.get(i + 2) & 255));
        }
        try { javax.imageio.ImageIO.write(img, "png", new java.io.File(file)); } catch (java.io.IOException e) { System.err.println("could not write " + file + ": " + e.getMessage()); }
    }

    private void toggleFullscreen() {
        long monitor = glfwGetPrimaryMonitor(); GLFWVidMode mode = glfwGetVideoMode(monitor);
        if (!fullscreen) {
            int[] a = new int[1], b = new int[1];
            glfwGetWindowPos(window, a, b); pos[0] = a[0]; pos[1] = b[0]; glfwGetWindowSize(window, a, b); pos[2] = a[0]; pos[3] = b[0];
            if (mode != null) glfwSetWindowMonitor(window, monitor, 0, 0, mode.width(), mode.height(), mode.refreshRate());
        } else glfwSetWindowMonitor(window, NULL, pos[0], pos[1], pos[2], pos[3], GLFW_DONT_CARE);
        fullscreen = !fullscreen;
    }
}
