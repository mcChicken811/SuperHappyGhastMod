package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;

/**
 * The flight crosshair: a point the mouse drags away from the screen's centre. It stays where it is left, and the ghast
 * keeps turning toward it, faster the further out it sits. Shots aim through it.
 *
 * <p>The mouse doesn't move the cursor directly. It moves a target, and the cursor follows as if on a spring, softly
 * when the target is close and quickly when it is far. Small corrections come out smooth and precise, hand tremor is
 * mostly lost, and large flicks still arrive promptly. Steering, aiming and drawing all use the cursor, not the target.
 */
public final class FlightCursor {
    /** Degrees a normal mouse movement would turn the view to drag the cursor from the centre to its limit. */
    public static final double REACH_DEGREES = 30.0;

    /** How far from the centre the cursor is drawn at its limit, as a share of the screen's height. */
    public static final double SCREEN_REACH = 0.3;

    /** Offsets below this share of the limit don't turn the ghast, so it can fly straight. */
    public static final double DEAD_ZONE = 0.08;

    /** How fast the cursor closes a small gap, per second. 10 covers about two thirds in a tenth of a second. */
    public static final double SOFT_FOLLOW = 10.0;

    /** How fast it closes a gap of {@link #FIRM_GAP} or more, per second. Lower either value for a heavier cursor. */
    public static final double FIRM_FOLLOW = 28.0;

    /** Gap, as a share of the limit, from which the cursor follows at its fastest. */
    public static final double FIRM_GAP = 0.6;

    // Longest step, in seconds, to follow at one strength, so the path is the same at any frame rate.
    private static final double MAX_STEP = 1.0 / 240.0;

    private double targetX;
    private double targetY;
    private double x;
    private double y;

    /** Creates a centred cursor. */
    public FlightCursor() {}

    /**
     * Drags the cursor's target, keeping it inside the cursor's circular limit. The cursor follows in {@link #follow}.
     *
     * @param yawDegrees how far right the same mouse movement would turn the view
     * @param pitchDegrees how far down it would turn the view
     */
    public void drag(double yawDegrees, double pitchDegrees) {
        targetX += yawDegrees / REACH_DEGREES;
        targetY += pitchDegrees / REACH_DEGREES;
        double length = Math.hypot(targetX, targetY);
        if (length > 1.0) {
            targetX /= length;
            targetY /= length;
        }
    }

    /**
     * Moves the cursor toward its target. Call it every frame. It never overshoots.
     *
     * @param seconds the time since the last call
     */
    public void follow(double seconds) {
        for (double left = seconds; left > 0.0; left -= MAX_STEP) {
            double gapX = targetX - x;
            double gapY = targetY - y;
            double firmness = Math.min(1.0, Math.hypot(gapX, gapY) / FIRM_GAP);
            double follow = SOFT_FOLLOW + (FIRM_FOLLOW - SOFT_FOLLOW) * firmness;
            double share = 1.0 - Math.exp(-follow * Math.min(left, MAX_STEP));
            x += gapX * share;
            y += gapY * share;
        }
    }

    /** Puts the cursor and its target back in the centre. */
    public void centre() {
        targetX = 0.0;
        targetY = 0.0;
        x = 0.0;
        y = 0.0;
    }

    /**
     * Returns the horizontal offset, for drawing.
     *
     * @return -1 at the left limit to 1 at the right
     */
    public double x() {
        return x;
    }

    /**
     * Returns the vertical offset, for drawing.
     *
     * @return -1 at the top limit to 1 at the bottom
     */
    public double y() {
        return y;
    }

    /**
     * Returns how hard the cursor turns the ghast right.
     *
     * @return -1 to 1, and 0 in the dead zone
     */
    public double yawInput() {
        return x * response();
    }

    /**
     * Returns how hard the cursor turns the ghast's nose down.
     *
     * @return -1 to 1, and 0 in the dead zone
     */
    public double pitchInput() {
        return y * response();
    }

    /**
     * Returns the direction the cursor points in, seen by a camera looking out along the ghast's face.
     *
     * @param fieldOfView the camera's vertical field of view in degrees
     * @return a unit vector in the ghast's frame: x to its left, y up, z forward
     */
    public Vector3d direction(double fieldOfView) {
        // Half the screen's height spans half the field of view.
        double perOffset = 2.0 * SCREEN_REACH * Math.tan(Math.toRadians(fieldOfView) / 2.0);
        return new Vector3d(-x * perOffset, -y * perOffset, 1.0).normalize();
    }

    // Scales the offset so turning starts from zero at the dead zone's edge and is full at the limit.
    private double response() {
        double length = Math.hypot(x, y);
        return length <= DEAD_ZONE ? 0.0 : (length - DEAD_ZONE) / (1.0 - DEAD_ZONE) / length;
    }
}
