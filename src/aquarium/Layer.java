package aquarium;

import static org.lwjgl.opengl.GL33.*;

/** A picture on the card that can be drawn into and read from. */
final class Layer {
    final int w, h, frame, colour, depth;

    /** filter: how it is read, GL_LINEAR or with steps; wrap: whether it repeats; deep: with depth that can be read as well. */
    Layer(int w, int h, int format, int filter, boolean wrap, boolean deep) {
        this.w = w; this.h = h; frame = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, frame);
        colour = texture(w, h, format, GL_RGBA, GL_FLOAT, filter, wrap);
        // all steps have to exist before the picture is tied to the frame: made afterwards, they may move it to another
        // place in memory, and what is drawn then never arrives (seen with Mesa 25.0.7 on Intel)
        if (filter != GL_LINEAR) glGenerateMipmap(GL_TEXTURE_2D);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colour, 0);
        depth = deep ? texture(w, h, GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, GL_NEAREST, false) : 0;
        if (deep) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("the card refuses a picture of " + w + "x" + h);
    }

    private static int texture(int w, int h, int format, int layout, int type, int filter, boolean wrap) {
        int t = glGenTextures(); glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, format, w, h, 0, layout, type, 0);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter == GL_NEAREST ? GL_NEAREST : GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap ? GL_REPEAT : GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap ? GL_REPEAT : GL_CLAMP_TO_EDGE);
        return t;
    }

    void target() { glBindFramebuffer(GL_FRAMEBUFFER, frame); glViewport(0, 0, w, h); }
    void read(int place) { glActiveTexture(GL_TEXTURE0 + place); glBindTexture(GL_TEXTURE_2D, colour); }
    void readDepth(int place) { glActiveTexture(GL_TEXTURE0 + place); glBindTexture(GL_TEXTURE_2D, depth); }
    void steps(int place) { read(place); glGenerateMipmap(GL_TEXTURE_2D); }
    void delete() { glDeleteFramebuffers(frame); glDeleteTextures(colour); if (depth != 0) glDeleteTextures(depth); }
}
