package aquarium;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import java.awt.image.BufferedImage;
import org.lwjgl.opengl.GL;

/** Lets the graphics card draw a single picture without any window. */
final class Snapshot {
    /** Draws the reef as it is now. Throws if the card cannot be used this way. */
    static BufferedImage take(Reef reef, int w, int h) {
        glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_NULL); if (!glfwInit()) throw new IllegalStateException("graphics library not available");
        try {
            glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_EGL_CONTEXT_API); GlWindow.version(); long win = glfwCreateWindow(64, 64, "", NULL, NULL);
            if (win == NULL) throw new IllegalStateException("no OpenGL 3.3 without a window");
            glfwMakeContextCurrent(win); GL.createCapabilities(); Stage stage = new Stage(reef); Layer out = new Layer(w, h, GL_RGBA8, GL_LINEAR, false, false);
            int again = Integer.getInteger("aquarium.timing", 0); stage.draw(out.frame, w, h, 1); glFinish();
            if (again > 0) { long t = System.nanoTime(); for (int i = 0; i < again; i++) { reef.step(1 / 30.0); stage.draw(out.frame, w, h, 1); } glFinish(); System.err.printf("%.2f ms per picture; card %.1f: %s%n", (System.nanoTime() - t) / 1e6 / again, stage.timing.all(), stage.timing); }
            int err = glGetError(); if (err != 0) System.err.println("the card reports error " + err);
            return Stage.read(w, h);
        } finally { glfwTerminate(); }
    }
}
