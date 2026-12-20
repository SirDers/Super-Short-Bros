package core;

/** Keep simulation and camera on the same paced JavaFX pulse clock. */
public final class FixedStep {
    private static final double STEP = 1.0 / 60;
    private double remaining;
    private double frameSeconds;
    private int slowFrames;
    private boolean classic;

    public void toggleClassic() {
        classic = !classic;
        System.out.println(classic ? "Frame pacing: classic" : "Frame pacing: smoothed");
    }

    public double frameSeconds() {
        return frameSeconds;
    }

    public double advance(double elapsed, Runnable tick) {
        // JavaFX can deliver a long interval followed by a short one.
        // Spread the timing correction across pulses instead of jumping
        // several tiles on the first draw after a pause.
        if (classic) {
            frameSeconds = Math.min(elapsed, STEP);
        } else if (frameSeconds == 0) {
            frameSeconds = elapsed > 3 * STEP ? STEP : elapsed;
        } else {
            // Discard isolated stalls. If slow frames persist, adapt up to
            // three ticks per draw instead of staying at the previous rate.
            slowFrames = elapsed > 3 * STEP ? slowFrames + 1 : 0;
            double sample = slowFrames == 1 ? frameSeconds : Math.min(elapsed, 3 * STEP);
            frameSeconds += (sample - frameSeconds) / 8;
        }
        remaining += frameSeconds;
        while (remaining + 1e-12 >= STEP) {
            tick.run();
            remaining -= STEP;
        }
        return Math.max(0, remaining / STEP);
    }
}
