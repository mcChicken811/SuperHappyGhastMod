package io.github.mcchicken811.superhappyghast.flight;

/**
 * Turns a hovering ghast after its pilot's look while they move it, and holds its heading while they don't.
 *
 * <p>Vanilla always turns it, so the two are never far apart, and moves it along its own heading. Here the pilot may look
 * behind and then press a key. So the movement has a course of its own, which starts along their look. It follows the
 * look as the heading does, and once the ghast has caught up the two are the same, as in vanilla.
 */
public final class HoverTurn {
    /** Share of the way to the pilot's look that vanilla turns a ghast in a tick. */
    public static final double RATE = 0.08;

    /** Ticks in which the turn gets up to speed, so a long one doesn't start with a jerk. */
    public static final int EASE_IN_TICKS = 5;

    private boolean moving;
    private int ticks;
    private double heading;
    private double course;

    /**
     * Steers for one tick.
     *
     * @param nowMoving whether the pilot moves the ghast forward, back or sideways
     * @param from the ghast's heading in degrees
     * @param look the pilot's yaw in degrees
     */
    public void tick(boolean nowMoving, double from, double look) {
        heading = from;
        if (!nowMoving) {
            moving = false;
            course = from;
            return;
        }
        if (!moving) {
            moving = true;
            ticks = 0;
            course = look;
        }
        ticks++;
        double rate = RATE * Math.min(1.0, (double) ticks / EASE_IN_TICKS);
        heading += difference(heading, look) * rate;
        course += difference(course, look) * rate;
    }

    /**
     * Returns the ghast's heading after this tick.
     *
     * @return the yaw in degrees
     */
    public double heading() {
        return heading;
    }

    /**
     * Returns how far the way the ghast should move is from its heading.
     *
     * @return the angle in degrees, positive as yaw grows
     */
    public double lead() {
        return difference(heading, course);
    }

    private static double difference(double from, double to) {
        double turn = (to - from) % 360.0;
        return turn >= 180.0 ? turn - 360.0 : turn < -180.0 ? turn + 360.0 : turn;
    }
}
