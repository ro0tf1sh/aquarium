package aquarium;

import java.awt.Color;

/**
 * Build plan of a fish seen from the side. All positions run from snout (0) to tail root (1);
 * heights and lengths are multiples of the fish's size.
 */
record Species(double len, double head, double eye, double[] backLine, double[] bellyLine,
               double d1a, double d1b, double d1h, double d2a, double d2b, double d2h, double ana, double anb, double anh,
               double pelT, double pelL, double pecL, double tailLen, double tailSpread, double fork, int pattern,
               Color back, Color fin, Color belly, double upper) {

    static final int PLAIN = 0, BARS = 1, SPOTS = 2, STRIPE = 3, SHARK = 4;
    private static final double[] KNOT = { 0, 0.08, 0.2, 0.35, 0.5, 0.65, 0.8, 0.92, 1 };

    /** Outline height at position t, read from nine sample values. */
    static double at(double[] line, double t) {
        for (int i = 1; i < KNOT.length; i++)
            if (t <= KNOT[i]) { double f = (t - KNOT[i - 1]) / (KNOT[i] - KNOT[i - 1]); f = f * f * (3 - 2 * f); return line[i - 1] + (line[i] - line[i - 1]) * f; }
        return line[line.length - 1];
    }

    /** Deep-bodied, spiny first dorsal fin, dark bars: the shape of a perch. */
    static final Species PERCH = new Species(4.3, 0.27, 0.13,
            new double[] { 0.20, 0.52, 0.86, 1.00, 0.90, 0.68, 0.40, 0.20, 0.17 }, new double[] { 0.26, 0.50, 0.74, 0.86, 0.80, 0.60, 0.36, 0.19, 0.17 },
            0.30, 0.56, 0.75, 0.60, 0.80, 0.55, 0.60, 0.78, 0.50, 0.36, 0.75, 0.80, 1.15, 0.80, 0.35, BARS,
            new Color(0x3a4630), new Color(0x8f4e2c), new Color(0xc9c4a0), 1.0);
    /** Heavy head, rounded fins, spotted: the shape of a grouper. */
    static final Species GROUPER = new Species(4.0, 0.33, 0.11,
            new double[] { 0.30, 0.62, 0.88, 0.98, 0.88, 0.70, 0.46, 0.28, 0.25 }, new double[] { 0.34, 0.64, 0.86, 0.94, 0.84, 0.64, 0.42, 0.27, 0.25 },
            0.32, 0.62, 0.45, 0.62, 0.86, 0.50, 0.62, 0.82, 0.42, 0.40, 0.65, 0.85, 0.95, 0.72, 0.08, SPOTS,
            new Color(0x4a382b), new Color(0x5e4838), new Color(0xb8a58b), 1.0);
    /** High back, steep forehead, silver with a fine stripe: the shape of a sea bream. */
    static final Species BREAM = new Species(4.0, 0.26, 0.12,
            new double[] { 0.24, 0.66, 0.98, 1.08, 0.94, 0.68, 0.38, 0.17, 0.14 }, new double[] { 0.24, 0.48, 0.70, 0.82, 0.76, 0.56, 0.32, 0.16, 0.14 },
            0.28, 0.78, 0.42, 0, 0, 0, 0.58, 0.78, 0.36, 0.36, 0.70, 0.95, 1.25, 0.95, 0.55, STRIPE,
            new Color(0x46545f), new Color(0x66757f), new Color(0xd3d9da), 1.0);
    /** Elongated and red, one long dorsal fin: the shape of a snapper. */
    static final Species SNAPPER = new Species(4.6, 0.28, 0.12,
            new double[] { 0.20, 0.50, 0.78, 0.88, 0.80, 0.62, 0.38, 0.19, 0.16 }, new double[] { 0.24, 0.46, 0.66, 0.76, 0.70, 0.54, 0.33, 0.18, 0.16 },
            0.30, 0.80, 0.50, 0, 0, 0, 0.60, 0.80, 0.40, 0.37, 0.70, 0.90, 1.20, 0.85, 0.45, PLAIN,
            new Color(0x6e2a2a), new Color(0x7f3535), new Color(0xd2a59c), 1.0);
    /** Dark, slender, large eye: the shape of a lanternfish, meant to carry light organs. */
    static final Species LANTERN = new Species(5.0, 0.26, 0.15,
            new double[] { 0.20, 0.46, 0.64, 0.68, 0.60, 0.46, 0.28, 0.14, 0.11 }, new double[] { 0.24, 0.46, 0.62, 0.68, 0.60, 0.44, 0.26, 0.13, 0.11 },
            0.40, 0.58, 0.45, 0.74, 0.82, 0.18, 0.60, 0.80, 0.34, 0.40, 0.50, 0.65, 1.05, 0.75, 0.50, PLAIN,
            new Color(0x0f2327), new Color(0x1f3f44), new Color(0x3c5c60), 1.0);
    /** Slim silver schooling fish: the shape of a herring. */
    static final Species HERRING = new Species(5.6, 0.22, 0.10,
            new double[] { 0.16, 0.36, 0.52, 0.58, 0.54, 0.42, 0.26, 0.13, 0.10 }, new double[] { 0.20, 0.38, 0.54, 0.62, 0.56, 0.42, 0.25, 0.12, 0.10 },
            0.44, 0.60, 0.42, 0, 0, 0, 0.68, 0.82, 0.26, 0.48, 0.40, 0.5, 1.10, 0.75, 0.60, PLAIN,
            new Color(0x34506a), new Color(0x6d8799), new Color(0xcfd8dc), 1.0);

    /** The same shape in pale yellow against the blue: easy to follow for a cat, whose eyes tell blue and yellow apart best. */
    static final Species PREY = new Species(5.6, 0.22, 0.10,
            new double[] { 0.16, 0.36, 0.52, 0.58, 0.54, 0.42, 0.26, 0.13, 0.10 }, new double[] { 0.20, 0.38, 0.54, 0.62, 0.56, 0.42, 0.25, 0.12, 0.10 },
            0.44, 0.60, 0.42, 0, 0, 0, 0.68, 0.82, 0.26, 0.48, 0.40, 0.5, 1.10, 0.75, 0.60, PLAIN,
            new Color(0xc99a1c), new Color(0xf2c94c), new Color(0xfff4c2), 1.0);

    /** Pointed snout, tall triangular fin, long upper tail lobe, gill slits: the shape of a shark. */
    static final Species REQUIEM = new Species(6.4, 0.24, 0.045,
            new double[] { 0.11, 0.34, 0.54, 0.62, 0.56, 0.42, 0.25, 0.12, 0.09 }, new double[] { 0.13, 0.34, 0.50, 0.56, 0.50, 0.37, 0.21, 0.11, 0.09 },
            0.36, 0.50, 0.85, 0.75, 0.81, 0.20, 0.74, 0.80, 0.18, 0.60, 0.40, 1.25, 1.35, 0.85, 0.60, SHARK,
            new Color(0x3a4552), new Color(0x333d49), new Color(0xbcc6cc), 1.4);

    static final Species[] LONERS = { PERCH, LANTERN, BREAM, GROUPER, SNAPPER, LANTERN };
}
