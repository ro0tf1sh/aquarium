package aquarium;

import static org.lwjgl.opengl.GL33.*;

/** Measures how long the graphics card works, without making anybody wait for the answer. */
final class Timing {
    private final int[][] query; private final boolean[] asked; private final String[] name; private int turn, open = -1;
    /** Milliseconds for each part, smoothed; 0 until the first answer. */
    final double[] ms;

    Timing(String... name) { this.name = name; query = new int[4][name.length]; asked = new boolean[4]; ms = new double[name.length]; for (int[] q : query) glGenQueries(q); }

    void begin() {
        turn = (turn + 1) % 4;
        if (asked[turn]) for (int i = 0; i < name.length; i++) { double v = glGetQueryObjectui64(query[turn][i], GL_QUERY_RESULT) / 1e6; ms[i] += ms[i] == 0 ? v : (v - ms[i]) * 0.1; }
        asked[turn] = true; open = -1;
    }
    /** The next part starts here. */
    void next() { if (open >= 0) glEndQuery(GL_TIME_ELAPSED); open++; if (open < name.length) glBeginQuery(GL_TIME_ELAPSED, query[turn][open]); }
    double all() { double s = 0; for (double v : ms) s += v; return s; }
    @Override public String toString() { StringBuilder b = new StringBuilder(); for (int i = 0; i < name.length; i++) b.append(String.format("%s %.1f  ", name[i], ms[i])); return b.toString(); }
}
