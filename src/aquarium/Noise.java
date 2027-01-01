package aquarium;

/** Smooth random values in space, the raw material of rock and sand. */
final class Noise {
    private final int salt;

    Noise(long seed) { salt = (int) (seed ^ seed >>> 32) * 0x27d4eb2d; }

    private float corner(int x, int y, int z) {
        int h = salt ^ x * 0x8da6b343 ^ y * 0xd8163841 ^ z * 0xcb1ab31f;
        h = (h ^ h >>> 15) * 0x2c1b3c6d; h = (h ^ h >>> 12) * 0x297a2d39; h ^= h >>> 15;
        return (h & 0xffffff) / (float) 0x7fffff - 1f;
    }

    /** One layer, -1 to 1. */
    float at(double px, double py, double pz) {
        int x = (int) Math.floor(px), y = (int) Math.floor(py), z = (int) Math.floor(pz);
        float u = (float) (px - x), v = (float) (py - y), w = (float) (pz - z);
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w);
        float a = mix(corner(x, y, z), corner(x + 1, y, z), u), b = mix(corner(x, y + 1, z), corner(x + 1, y + 1, z), u),
              c = mix(corner(x, y, z + 1), corner(x + 1, y, z + 1), u), d = mix(corner(x, y + 1, z + 1), corner(x + 1, y + 1, z + 1), u);
        return mix(mix(a, b, v), mix(c, d, v), w);
    }

    /** Several layers, each twice as fine and half as strong. */
    float layers(double x, double y, double z, int n) {
        float sum = 0, amp = 0.5f;
        for (int i = 0; i < n; i++) { sum += amp * at(x, y, z); x = x * 2.03 + 17.1; y = y * 2.03 - 5.3; z = z * 2.03 + 9.7; amp *= 0.5f; }
        return sum;
    }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
