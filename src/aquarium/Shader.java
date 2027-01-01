package aquarium;

import static org.lwjgl.opengl.GL33.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** One program for the graphics card, read from the folder shaders. */
final class Shader {
    final int id;
    private final Map<String, Integer> place = new HashMap<>();

    /** common: whether both parts begin with the shared piece common.glsl. */
    Shader(String vertex, String fragment, boolean common) {
        int v = part(GL_VERTEX_SHADER, vertex, common), f = part(GL_FRAGMENT_SHADER, fragment, common);
        id = glCreateProgram(); glAttachShader(id, v); glAttachShader(id, f); glLinkProgram(id);
        if (glGetProgrami(id, GL_LINK_STATUS) == 0) throw new IllegalStateException(vertex + " + " + fragment + ": " + glGetProgramInfoLog(id));
        glDeleteShader(v); glDeleteShader(f);
        int block = glGetUniformBlockIndex(id, "Frame"); if (block != GL_INVALID_INDEX) glUniformBlockBinding(id, block, 0);
        // the prepared pictures always lie in the same places
        use(); set("uNoise", 0); set("uNet", 1); set("uWave", 2); set("uSlope", 8);
    }

    private static int part(int type, String name, boolean common) {
        int s = glCreateShader(type); glShaderSource(s, "#version 330 core\n" + (type == GL_FRAGMENT_SHADER ? "#define FRAGMENT\n" : "") + (common ? text("common.glsl") : "") + "\n#line 1\n" + text(name)); glCompileShader(s);
        if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new IllegalStateException(name + ": " + glGetShaderInfoLog(s));
        return s;
    }

    private static String text(String name) {
        try (InputStream in = Shader.class.getResourceAsStream("shaders/" + name)) {
            if (in == null) throw new IllegalStateException("shader " + name + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    Shader use() { glUseProgram(id); return this; }
    private int at(String name) { return place.computeIfAbsent(name, n -> glGetUniformLocation(id, n)); }
    Shader set(String name, int v) { glUniform1i(at(name), v); return this; }
    Shader set(String name, double v) { glUniform1f(at(name), (float) v); return this; }
    Shader set(String name, float[] m) { glUniformMatrix3fv(at(name), false, m); return this; }
    Shader way(String name, float[] v) { glUniform4fv(at(name), v); return this; }
    Shader set(String name, double a, double b) { glUniform2f(at(name), (float) a, (float) b); return this; }
    Shader set(String name, double a, double b, double c, double d) { glUniform4f(at(name), (float) a, (float) b, (float) c, (float) d); return this; }
}
