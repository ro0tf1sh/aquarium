package aquarium;

import java.util.Random;

/** What every picture of the tank has in common: the time of day, the music, the guests by name and the paw on the glass. */
abstract class Habitat {
    /** Guests and how often they come, relative to each other. The keys 1 to 9 call them in this order. */
    static final String[] GUESTS = { "whale", "shark", "turtle", "record", "floppies", "cassette", "television", "tapehead", "bottle" };
    private static final int[] WEIGHT = { 6, 4, 6, 3, 3, 4, 2, 3, 4 };

    double t, hour = -1, pace = 1;
    /** A whole day passes in this many seconds; 0: the tank keeps the time of the clock (or of hour, if that is set). */
    double dayLength;
    /** How loud the music is, 0 to 1, and the beat that just fell, 1 fading to 0. Both stay 0 while nobody listens. */
    double music, beat;
    /** Cat cinema: bright fish join the others, dart about and flee from whatever touches the glass. */
    boolean cats;
    final Random rnd;
    /** Beats that have fallen and are not answered with bubbles yet. */
    protected int bursts;
    private final double startHour = java.time.LocalTime.now().toSecondOfDay() / 3600.0;
    private double heard, nextVisit = 8;
    private Ear ear;

    Habitat(long seed) { rnd = new Random(seed); }

    abstract void step(double dt);
    /** Calls a guest by name. Returns false if the name is unknown. */
    abstract boolean summon(String name);
    /** Something touched the glass at this point of the picture (given in the units of a picture pw by ph large). */
    abstract void pawAt(double px, double py, double pw, double ph);
    /** Food falls into the water at this point of the picture. */
    void feed(double px, double py, double pw, double ph) { }
    /** Tells the tank how wide the picture is compared to its height. */
    abstract void aspect(double ratio);
    /** How many guests are in the tank right now. */
    protected abstract int guests();

    /** The time of day in the tank, 0 to 24. */
    double hourNow() {
        if (dayLength > 0) return ((hour >= 0 ? hour : startHour) + t * 24 / dayLength) % 24;
        return hour >= 0 ? hour % 24 : java.time.LocalTime.now().toNanoOfDay() / 3.6e12;
    }

    /** 0 at night, 1 at noon. */
    double daylight() { return Math.max(0, Math.min(1, (Math.cos((hourNow() - 13) * Math.PI / 12) + 0.35) / 1.1)); }

    /** 1 while the sun stands low, at dawn and at dusk; 0 by day and at night. */
    double twilight() { return Math.max(0, 1 - Math.abs(daylight() - 0.3) / 0.3); }

    /** Lets the tank listen to what the computer plays, or stops that. */
    void listen(boolean on) {
        if (on) { if (ear == null) ear = new Ear(); ear.start(); hear(0, 1); }
        else if (ear != null) { ear.stop(); heard = 0; }
    }

    boolean listening() { return ear != null && ear.listening(); }

    /** Tells the tank what was heard: how loud it is (0 to 1) and how many beats fell since the last time. */
    void hear(double level, int beats) {
        heard = Math.max(0, Math.min(1, level));
        if (beats > 0) { beat = 1; bursts = Math.min(3, bursts + beats); }
    }

    /** Moves the clock and the music on. Every tank calls this first in its step. */
    protected void advance(double dt) {
        t += dt;
        if (listening()) hear(ear.level(), ear.takeBeats());
        music += (heard - music) * (1 - Math.exp(-dt / 0.4)); beat *= Math.exp(-dt / 0.22);
        if (music < 1e-4) music = 0;
        if (beat < 1e-4) beat = 0;
    }

    /** Lets a guest in from time to time. */
    protected void schedule() {
        if (t < nextVisit) return;
        // at night the tank is left alone more
        nextVisit = t + (24 + rnd.nextDouble() * 22) * pace * (1 + 1.2 * (1 - daylight()));
        if (guests() >= 2) return;
        int sum = 0; for (int w : WEIGHT) sum += w;
        int pick = rnd.nextInt(sum), i = 0;
        while (pick >= WEIGHT[i]) pick -= WEIGHT[i++];
        summon(GUESTS[i]);
    }
}
