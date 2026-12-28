package aquarium;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Listens to what the computer is playing, so the tank can move with the music. The sound is read from the
 * output of the sound server, turned into two numbers (how loud, and whether a beat just fell) and thrown
 * away. Nothing is stored and nothing leaves the program.
 */
final class Ear {
    static final int RATE = 22050;
    /** So many samples are judged at a time: 23 ms. */
    private static final int BLOCK = 512;
    /** Below this (-66 dB) it is silence, whatever was loudest before. */
    private static final double SILENCE = 2.5e-7;
    /** Recorders that are tried in this order. Each writes mono 16 bit little endian to its standard output. */
    private static final List<List<String>> RECORDERS = List.of(
            List.of("parec", "--device=@DEFAULT_MONITOR@", "--format=s16le", "--rate=" + RATE, "--channels=1", "--raw", "--latency-msec=40", "--client-name=Aquarium"),
            List.of("pw-record", "-P", "{ stream.capture.sink = true }", "--format", "s16", "--rate", "" + RATE, "--channels", "1", "--raw", "--latency", "40ms", "-"));

    private final double lowpass = 1 - Math.exp(-2 * Math.PI * 150 / RATE);
    private double low, sumAll, sumLow, loudest, bassUsual, bassBefore, sinceBeat = 9, smooth;
    private int filled;
    private volatile double level;
    private final AtomicInteger beats = new AtomicInteger();

    private volatile Process process;
    private volatile boolean running;
    /** Counts the starts: a listener of an earlier start ends itself, also when the next start came at once. */
    private volatile int turn;
    /** After this many seconds of nothing but zeros the recorder is started anew: the sound may have moved to another output. */
    private static final double DEAD = 15;
    private Thread thread;

    /** How loud it is right now, 0 (silence) to 1 (as loud as it got lately). */
    double level() { return level; }

    /** How many beats fell since this was asked last. */
    int takeBeats() { return beats.getAndSet(0); }

    /** Judges samples. Separate from the recorder, so it can be fed anything. */
    void feed(short[] samples, int n) {
        for (int i = 0; i < n; i++) {
            double x = samples[i] / 32768.0;
            low += (x - low) * lowpass;
            sumAll += x * x; sumLow += low * low;
            if (++filled == BLOCK) { block(sumAll / BLOCK, sumLow / BLOCK, BLOCK / (double) RATE); filled = 0; sumAll = 0; sumLow = 0; }
        }
    }

    private void block(double all, double bass, double dt) {
        // loudness against the loudest of the last half minute, so quiet and loud listeners see the same tank
        loudest = Math.max(all, loudest * Math.exp(-dt / 30));
        double now = all < SILENCE ? 0 : Math.sqrt(all / Math.max(loudest, SILENCE * 40));
        smooth += (now - smooth) * (now > smooth ? 0.5 : 1 - Math.exp(-dt / 0.35));
        level = Math.max(0, Math.min(1, smooth));
        // a beat: the bass jumps, well above what it usually is, and the last one is a moment ago.
        // It has to rise from one moment to the next: a tone that only goes on is no beat.
        sinceBeat += dt;
        if (bass > SILENCE && bass > bassUsual * 2.2 && bass > bassBefore * 1.5 && sinceBeat > 0.22) { beats.incrementAndGet(); sinceBeat = 0; }
        bassBefore = bass;
        bassUsual += (bass - bassUsual) * (1 - Math.exp(-dt / 0.9));
    }

    /** Starts listening. Returns at once; if no recorder can be started the ear stays deaf and says so once. */
    synchronized void start() {
        if (running) return;
        running = true;
        final int mine = ++turn;
        thread = new Thread(() -> listen(mine), "ear");
        thread.setDaemon(true); thread.start();
    }

    /** Stops listening and ends the recorder. */
    synchronized void stop() {
        running = false; turn++; level = 0; beats.set(0);
        Process p = process;
        if (p != null) p.destroy();
        if (thread != null) thread.interrupt();
        thread = null;
    }

    boolean listening() { return running; }

    private boolean mine(int my) { return running && turn == my; }

    private void listen(int my) {
        boolean told = false;
        while (mine(my)) {
            boolean heard = false;
            for (List<String> command : RECORDERS) {
                if (!mine(my)) return;
                try {
                    Process p = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).redirectInput(ProcessBuilder.Redirect.from(new java.io.File("/dev/null"))).start();
                    process = p;
                    // however the program ends, the recorder ends with it
                    Thread end = new Thread(p::destroy);
                    Runtime.getRuntime().addShutdownHook(end);
                    try { heard = read(p.getInputStream(), my); }
                    finally {
                        p.destroy(); process = null;
                        try { Runtime.getRuntime().removeShutdownHook(end); } catch (IllegalStateException e) { /* the program is ending */ }
                    }
                } catch (IOException e) { /* this recorder is not installed: the next one */ }
                if (heard) break;
            }
            if (!mine(my)) return;
            level = 0;
            if (!heard && !told) { told = true; System.err.println("cannot listen to the music: neither parec nor pw-record delivers sound; the tank stays as it is"); }
            // the sound server may come back, or the output may have changed: try again in a while
            try { Thread.sleep(heard ? 500 : 5000); } catch (InterruptedException e) { return; }
        }
    }

    /** Reads until the recorder ends. Returns true if it delivered sound at all. */
    private boolean read(InputStream in, int my) throws IOException {
        byte[] bytes = new byte[2 * BLOCK]; short[] samples = new short[BLOCK]; boolean any = false; int have = 0; long zeros = 0;
        while (mine(my)) {
            int n = in.read(bytes, have, bytes.length - have);
            if (n < 0) break;
            have += n; int pairs = have / 2;
            for (int i = 0; i < pairs; i++) samples[i] = (short) ((bytes[2 * i] & 255) | bytes[2 * i + 1] << 8);
            if (pairs > 0) {
                feed(samples, pairs); any = true;
                boolean sound = false;
                for (int i = 0; i < pairs && !sound; i++) sound = samples[i] != 0;
                zeros = sound ? 0 : zeros + pairs;
                // the recorder holds on to the output it found at its start. Nothing at all for a while: look again
                if (zeros > DEAD * RATE) break;
            }
            // an odd byte waits for its other half
            if (have % 2 == 1) bytes[0] = bytes[have - 1];
            have %= 2;
        }
        return any;
    }
}
