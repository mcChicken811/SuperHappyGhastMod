package io.github.mcchicken811.superhappyghast.flight;

import java.util.random.RandomGenerator;

/**
 * The unsteadiness of an aim that has just locked onto a mob. The aim wanders at random around its target, less and
 * less the longer the lock holds, until it is steady. A new or broken lock starts over.
 *
 * <p>Offsets are shares of the aiming circle's radius, so a larger circle, which locks more easily, is less accurate at
 * first.
 */
public final class AimSway {
    /** Furthest the aim wanders at first, as a share of the circle's radius. */
    public static final double START = 0.8;

    /** Ticks of holding a lock until the aim is steady. */
    public static final int STEADY_TICKS = 40;

    // Ticks to drift from one random point to the next.
    private static final int DRIFT_TICKS = 6;

    private final RandomGenerator random;
    private int ticks;
    private double fromX;
    private double fromY;
    private double toX;
    private double toY;

    /**
     * Creates an unsteady aim.
     *
     * @param random picks the points the aim wanders between
     */
    public AimSway(RandomGenerator random) {
        this.random = random;
        restart();
    }

    /** Goes back to the starting unsteadiness, from a new random place. */
    public void restart() {
        ticks = 0;
        pickNext();
        pickNext();
    }

    /** Advances by one tick of holding the lock. */
    public void tick() {
        ticks++;
        if (ticks % DRIFT_TICKS == 0) {
            pickNext();
        }
    }

    /**
     * Returns how far the aim can wander now.
     *
     * @return a share of the circle's radius, from {@link #START} down to 0
     */
    public double reach() {
        return START * Math.max(0.0, 1.0 - (double) ticks / STEADY_TICKS);
    }

    /**
     * Returns how far right of the target the aim is.
     *
     * @return a share of the circle's radius
     */
    public double x() {
        return between(fromX, toX) * reach();
    }

    /**
     * Returns how far below the target the aim is.
     *
     * @return a share of the circle's radius
     */
    public double y() {
        return between(fromY, toY) * reach();
    }

    private double between(double from, double to) {
        return from + (to - from) * FlightAttitude.ease((double) (ticks % DRIFT_TICKS) / DRIFT_TICKS);
    }

    // A random point spread evenly over the unit circle.
    private void pickNext() {
        fromX = toX;
        fromY = toY;
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double distance = Math.sqrt(random.nextDouble());
        toX = distance * Math.cos(angle);
        toY = distance * Math.sin(angle);
    }
}
