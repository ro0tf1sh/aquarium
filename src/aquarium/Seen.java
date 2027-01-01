package aquarium;

import static org.lwjgl.system.MemoryUtil.NULL;

import java.lang.invoke.MethodHandles;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWayland;
import org.lwjgl.system.APIUtil;
import org.lwjgl.system.Callback;
import org.lwjgl.system.CallbackI;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.system.libffi.LibFFI;

/**
 * Whether anybody can see the window. Wayland never tells a program that it is minimised. But it says for every picture
 * when the next one is wanted (wl_surface.frame), and for a window nobody sees it stays silent.
 */
final class Seen {
    /** Silent for so long means hidden, in seconds. */
    private static final double SILENT = 0.7;
    private static final int SURFACE_FRAME = 3;
    private final long surface, callbackType, construct, listen, destroy;
    private final PointerBuffer arguments = MemoryUtil.memCallocPointer(1), listener = MemoryUtil.memAllocPointer(1);
    private final Wanted wanted = new Wanted();
    private long asked; private double since;

    private Seen(long surface, SharedLibrary wayland) {
        this.surface = surface; callbackType = APIUtil.apiGetFunctionAddress(wayland, "wl_callback_interface"); construct = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_marshal_array_constructor");
        listen = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_add_listener"); destroy = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_destroy"); listener.put(0, wanted.address());
    }

    /** The watcher of this window; null where it is not needed (not Wayland) or cannot be had. */
    static Seen of(long window) {
        if (GLFW.glfwGetPlatform() != GLFW.GLFW_PLATFORM_WAYLAND) return null;
        try { long s = GLFWNativeWayland.glfwGetWaylandWindow(window); return s == NULL ? null : new Seen(s, APIUtil.apiCreateLibrary("libwayland-client.so.0")); }
        catch (RuntimeException | LinkageError e) { System.err.println("cannot tell whether the window is minimised: " + e.getMessage()); return null; }
    }

    /** Call right before a picture is handed over: asks to be told when the next one is wanted. */
    void ask() {
        if (asked != NULL) return;
        asked = JNI.invokePPPP(surface, SURFACE_FRAME, arguments.address(), callbackType, construct); since = GLFW.glfwGetTime();
        if (asked != NULL) JNI.invokePPPI(asked, listener.address(), NULL, listen);
    }

    /** True while the desktop has not wanted a picture for a while. The answer comes in with the window's events. */
    boolean hidden() { return asked != NULL && GLFW.glfwGetTime() - since > SILENT; }

    private void forget() { if (asked != NULL) { JNI.invokePV(asked, destroy); asked = NULL; } }

    /** Before the window goes. */
    void free() { forget(); wanted.free(); MemoryUtil.memFree(arguments); MemoryUtil.memFree(listener); }

    /** void done(void *data, struct wl_callback *callback, uint32_t time) */
    private final class Wanted extends Callback implements CallbackI {
        private static final Descriptor SHAPE = new Descriptor(Wanted.class, MethodHandles.lookup(), APIUtil.apiCreateCIF(LibFFI.ffi_type_void, LibFFI.ffi_type_pointer, LibFFI.ffi_type_pointer, LibFFI.ffi_type_uint32));
        Wanted() { super(SHAPE); }
        @Override public Descriptor getDescriptor() { return SHAPE; }
        @Override public long address() { return super.address(); }
        @Override public void callback(long result, long args) { forget(); }
    }
}
