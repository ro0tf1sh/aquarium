package aquarium;

import static org.lwjgl.system.MemoryUtil.NULL;
import static org.lwjgl.system.MemoryUtil.memGetAddress;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.libffi.LibFFI.*;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWayland;
import org.lwjgl.system.APIUtil;
import org.lwjgl.system.Callback;
import org.lwjgl.system.CallbackI;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.system.libffi.FFICIF;
import org.lwjgl.system.libffi.FFIType;

/**
 * Fingers and paws on a touch screen. GLFW hands on the mouse only, and Wayland does not turn a finger into one, so the
 * tank asks for the touch screen itself (wl_seat, wl_touch). What is heard comes in with the window's events.
 */
final class Touch {
    /** What a finger does: it comes down at a place of the window, or it is moved to one. */
    interface Finger { void at(double x, double y, boolean down); }

    private static final int GET_REGISTRY = 1, BIND = 0, GET_TOUCH = 2, CAN_TOUCH = 4;
    private final long surface, construct, listen, destroy, seatType, touchType;
    private final Finger finger;
    private final List<Heard> heard = new ArrayList<>(); private final List<PointerBuffer> tables = new ArrayList<>();
    private final PointerBuffer seatEvents, touchEvents, none = table();
    private final long registry;
    /** The seats by their number, and the touch screen of each seat that has one. */
    private final Map<Integer, Long> seats = new LinkedHashMap<>(); private final Map<Long, Long> screens = new LinkedHashMap<>();
    /** The fingers on the glass, the latest at the end. */
    private final Map<Long, double[]> fingers = new LinkedHashMap<>();

    private Touch(long display, long surface, SharedLibrary wayland, Finger finger) {
        this.surface = surface; this.finger = finger; construct = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_marshal_array_constructor");
        listen = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_add_listener"); destroy = APIUtil.apiGetFunctionAddress(wayland, "wl_proxy_destroy");
        seatType = APIUtil.apiGetFunctionAddress(wayland, "wl_seat_interface"); touchType = APIUtil.apiGetFunctionAddress(wayland, "wl_touch_interface");
        // every event begins with the listener's own data and the object it comes from
        seatEvents = table(new Heard(Heard.NUMBER, a -> able(pointer(a, 1), number(a, 2))));
        touchEvents = table(
            new Heard(Heard.DOWN, a -> { if (pointer(a, 4) == surface) put(pointer(a, 1), number(a, 5), number(a, 6), number(a, 7), true); }),
            new Heard(Heard.UP, a -> fingers.remove(key(pointer(a, 1), number(a, 4)))),
            new Heard(Heard.MOTION, a -> { if (fingers.containsKey(key(pointer(a, 1), number(a, 3)))) put(pointer(a, 1), number(a, 3), number(a, 4), number(a, 5), false); }),
            new Heard(Heard.PLAIN, a -> { }), new Heard(Heard.PLAIN, a -> fingers.clear()));
        PointerBuffer offers = table(new Heard(Heard.GLOBAL, a -> { if (MemoryUtil.memASCII(pointer(a, 3)).equals("wl_seat")) seat(number(a, 2), pointer(a, 3)); }), new Heard(Heard.NUMBER, a -> gone(number(a, 2))));
        registry = JNI.invokePPPP(display, GET_REGISTRY, none.address(), APIUtil.apiGetFunctionAddress(wayland, "wl_registry_interface"), construct);
        if (registry != NULL) JNI.invokePPPI(registry, offers.address(), NULL, listen);
    }

    /** Listens for this window; null where it is not needed (not Wayland: there a finger already counts as the mouse) or cannot be had. */
    static Touch of(long window, Finger finger) {
        if (GLFW.glfwGetPlatform() != GLFW.GLFW_PLATFORM_WAYLAND) return null;
        try { long d = GLFWNativeWayland.glfwGetWaylandDisplay(), s = GLFWNativeWayland.glfwGetWaylandWindow(window); return d == NULL || s == NULL ? null : new Touch(d, s, APIUtil.apiCreateLibrary("libwayland-client.so.0"), finger); }
        catch (RuntimeException | LinkageError e) { System.err.println("cannot listen to the touch screen: " + e.getMessage()); return null; }
    }

    /** A finger that rests on the glass is still there: call once for every picture. */
    void hold() { double[] last = null; for (double[] f : fingers.values()) last = f; if (last != null) finger.at(last[0], last[1], false); }

    private void seat(int name, long type) {
        PointerBuffer a = MemoryUtil.memCallocPointer(4);
        try {
            // in the first version of the protocol a seat tells what it has and nothing else; that is all that is needed
            a.put(0, name & 0xffffffffL).put(1, type).put(2, 1); long s = JNI.invokePPPP(registry, BIND, a.address(), seatType, construct);
            if (s != NULL) { seats.put(name, s); JNI.invokePPPI(s, seatEvents.address(), NULL, listen); }
        } finally { MemoryUtil.memFree(a); }
    }

    /** A touch screen can come and go while the tank runs. */
    private void able(long seat, int what) {
        boolean can = (what & CAN_TOUCH) != 0;
        if (can && !screens.containsKey(seat)) { none.put(0, NULL); long t = JNI.invokePPPP(seat, GET_TOUCH, none.address(), touchType, construct); if (t != NULL) { screens.put(seat, t); JNI.invokePPPI(t, touchEvents.address(), NULL, listen); } }
        else if (!can && screens.containsKey(seat)) { JNI.invokePV(screens.remove(seat), destroy); fingers.clear(); }
    }

    private void gone(int name) { Long s = seats.remove(name); if (s != null) { able(s, 0); JNI.invokePV(s, destroy); } }

    private void put(long screen, int id, int x, int y, boolean down) {
        long k = key(screen, id); double[] at = { x / 256.0, y / 256.0 }; fingers.remove(k); fingers.put(k, at); finger.at(at[0], at[1], down);
    }

    private static long key(long screen, int id) { return screen * 31 + id; }

    /** Before the window goes. */
    void free() {
        for (Integer n : List.copyOf(seats.keySet())) gone(n);
        if (registry != NULL) JNI.invokePV(registry, destroy);
        for (Heard h : heard) h.free(); for (PointerBuffer t : tables) MemoryUtil.memFree(t);
    }

    /** The addresses of some listeners in a row, as Wayland wants them; one empty place if there are none. */
    private PointerBuffer table(Heard... events) {
        PointerBuffer t = MemoryUtil.memCallocPointer(Math.max(1, events.length)); for (int i = 0; i < events.length; i++) { t.put(i, events[i].address()); heard.add(events[i]); }
        tables.add(t); return t;
    }

    private static long pointer(long args, int i) { return memGetAddress(memGetAddress(args + (long) i * Long.BYTES)); }
    private static int number(long args, int i) { return memGetInt(memGetAddress(args + (long) i * Long.BYTES)); }

    /** One kind of event, told by Wayland. */
    private static final class Heard extends Callback implements CallbackI {
        interface Event { void with(long args); }
        private static final FFIType P = ffi_type_pointer, U = ffi_type_uint32, I = ffi_type_sint32;
        static final Descriptor PLAIN = shape(P, P), NUMBER = shape(P, P, U), GLOBAL = shape(P, P, U, P, U), DOWN = shape(P, P, U, U, P, I, I, I), UP = shape(P, P, U, U, I), MOTION = shape(P, P, U, I, I, I);
        private final Descriptor shape; private final Event event;

        private static Descriptor shape(FFIType... of) { FFICIF c = APIUtil.apiCreateCIF(ffi_type_void, of); return new Descriptor(Heard.class, MethodHandles.lookup(), c); }
        Heard(Descriptor shape, Event event) { super(shape); this.shape = shape; this.event = event; }
        @Override public Descriptor getDescriptor() { return shape; }
        @Override public long address() { return super.address(); }
        @Override public void callback(long result, long args) { event.with(args); }
    }
}
