package io.github.mcchicken811.superhappyghast.flight;

/**
 * Turns a hovering ghast after its pilot's look while they move it, and holds its heading while they don't.
 *
 * <p>Vanilla always turns it, so the two are never far apart, and moves it along its own heading. Here the pilot may look
 * behind and then press a key. So the movement has a course of its own, which starts along their look. It follows the
 * look as the heading does, and once the ghast has caught up the two are the same, as in vanilla.
 *
 * <p>The turn has inertia. The ghast speeds it up and slows it down in proportion to what is missing, less for a heavy one,
 * so it starts gently and runs on for a moment after the pilot lets go. It never swings past where the pilot looks.
 */
public final class HoverTurn {
    /** Share of the way to the pilot's look that vanilla turns a ghast in a tick. */
    public static final double RATE = 0.08;

    /**
     * Share of what is missing in the turn's speed that a ghast without blocks makes up in a tick. With less than four times
     * {@link #RATE} the ghast would swing past where the pilot looks.
     */
    public static final double RESPONSE = 0.35;

    /** The same for stopping once the pilot lets go. */
    public static final double STOPPING = 0.7;

    // Degrees a tick so slow that the turn is over.
    private static final double STILL = 0.005;

    private boolean moving;
    private double heading;
    private double course;
    // Degrees per tick.
    private double rate;
    private double courseRate;

    /**
     * Steers for one tick.
     *
     * @param nowMoving whether the pilot moves the ghast forward, back or sideways
     * @param from the ghast's heading in degrees
     * @param look the pilot's yaw in degrees
     * @param slowdown how many times longer the ghast takes to turn with what it carries, at least 1
     */
    public void tick(boolean nowMoving, double from, double look, double slowdown) {
        if (nowMoving && !moving) {
            course = look;
            courseRate = 0.0;
        }
        moving = nowMoving;
        rate = turned(rate, nowMoving ? difference(from, look) : 0.0, nowMoving ? RESPONSE : STOPPING, slowdown);
        if (!nowMoving && Math.abs(rate) < STILL) {
            rate = 0.0;
        }
        heading = from + rate;
        if (nowMoving) {
            courseRate = turned(courseRate, difference(course, look), RESPONSE, slowdown);
            course += courseRate;
        } else {
            course = heading;
        }
    }

    /** Stops the turn, for another ghast or after it was turned in another way. */
    public void reset() {
        moving = false;
        rate = 0.0;
        courseRate = 0.0;
    }

    // Both shares shrink with the load. Otherwise a heavy ghast couldn't stop the turn in time, and would swing past.
    private static double turned(double rate, double missing, double response, double slowdown) {
        return rate + (missing * RATE / slowdown - rate) * response / slowdown;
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
