package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;

/**
 * The flight crosshair: a point the mouse drags away from the screen's centre. It stays where it is left, and the ghast
 * keeps turning toward it, faster the further out it sits. Shots aim through it.
 */
public final class FlightCursor {
    /** Degrees a normal mouse movement would turn the view to drag the cursor from the centre to its limit. */
    public static final double REACH_DEGREES = 30.0;

    /** How far from the centre the cursor is drawn at its limit, as a share of the screen's height. */
    public static final double SCREEN_REACH = 0.3;

    /** Offsets below this share of the limit don't turn the ghast, so it can fly straight. */
    public static final double DEAD_ZONE = 0.08;

    private double x;
    private double y;

    /** Creates a centred cursor. */
    public FlightCursor() {}

    /**
     * Drags the cursor, keeping it inside its circular limit.
     *
     * @param yawDegrees how far right the same mouse movement would turn the view
     * @param pitchDegrees how far down it would turn the view
     */
    public void drag(double yawDegrees, double pitchDegrees) {
        x += yawDegrees / REACH_DEGREES;
        y += pitchDegrees / REACH_DEGREES;
        double length = Math.hypot(x, y);
        if (length > 1.0) {
            x /= length;
            y /= length;
        }
    }

    /** Puts the cursor back in the centre. */
    public void centre() {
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
