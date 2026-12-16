package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Lets the pilot's third-person camera trail the ghast, so the ghast moves and turns on screen. The view falls behind the
 * ghast's turns, and the camera falls behind its movement, which also pulls it back when the ghast speeds up.
 *
 * <p>Turns here are in the view's own axes: x to the right, y up and z back, toward the camera. The class has no game
 * dependencies.
 */
public final class ChaseMotion {
    /** Ticks in which the view makes up about two thirds of what it has fallen behind a turn. */
    public static final double TURN_TICKS = 5.0;

    /** Ticks in which the camera makes up about two thirds of what it has fallen behind the ghast. */
    public static final double TRAIL_TICKS = 4.0;

    /** The furthest the view can fall behind a turn, in degrees. The fastest turns and rolls stay below it. */
    public static final double MAX_TURN = 30.0;

    /** The furthest the camera can fall behind the ghast, in blocks, from its usual distance. */
    public static final double MAX_TRAIL = 8.0;

    /**
     * The share of the view's lag by which the camera also swings round the ghast: in pitch, yaw and roll. That much of it
     * keeps the ghast in place, and the rest moves it across the screen: less in pitch, where it would meet the crosshair
     * or the hotbar. It rolls on the spot.
     */
    private static final Vector3dc SWING = new Vector3d(0.6, 0.5, 1.0);

    // How much of the trailing shows across the screen and toward the camera. A fast ghast skids outward in a turn, which
    // would otherwise cancel its move into the turn.
    private static final Vector3dc TRAILING = new Vector3d(0.5, 0.5, 1.0);

    // About where the camera stands for a bare ghast. Closer than this it trails less, so the ghast doesn't shrink more.
    private static final double USUAL_DISTANCE = 20.0;
    // Blocks in a tick that only a teleport moves.
    private static final double TELEPORT = 10.0;

    private final CameraLag turn = new CameraLag(TURN_TICKS, MAX_TURN);
    private final CameraLag trail = new CameraLag(TRAIL_TICKS, MAX_TRAIL);

    /** Creates a camera that has caught up. */
    public ChaseMotion() {}

    /**
     * Goes on to the next tick.
     *
     * @param turned how far the view it follows turns in that tick, as degrees about the view's axes
     * @param moved how far the ghast moves in that tick, along the world's axes
     */
    public void tick(Vector3dc turned, Vector3dc moved) {
        turn.tick(turned);
        trail.tick(moved.length() > TELEPORT ? new Vector3d() : moved);
    }

    /** Catches up at once. */
    public void reset() {
        turn.reset();
        trail.reset();
    }

    /**
     * Returns how far the view is turned from the one it follows.
     *
     * @param partialTick the fraction of the current tick
     * @return the turn, in the axes of the view it follows
     */
    public Quaterniond turn(double partialTick) {
        return rotation(turn.at(partialTick));
    }

    /**
     * Moves the camera from its usual place to where it trails.
     *
     * @param place the usual place, for the view it follows
     * @param pivot what the camera swings round, measured from the pilot's eyes in the axes of the view it follows
     * @param view the rotation of the view it follows, from the view to the world
     * @param partialTick the fraction of the current tick
     * @return the place, measured in the axes of the view that {@link #turn} gives
     */
    public PilotView place(PilotView place, Vector3dc pivot, Quaterniondc view, double partialTick) {
        Vector3d behind = turn.at(partialTick);
        Vector3d camera = rotation(new Vector3d(behind).mul(SWING))
                .transform(new Vector3d(place.right(), place.up(), place.back()).sub(pivot)).add(pivot);
        camera.add(view.transformInverse(trail.at(partialTick)).mul(TRAILING)
                .mul(Math.min(1.0, place.back() / USUAL_DISTANCE)));
        rotation(behind).transformInverse(camera);
        return new PilotView(camera.x, camera.y, camera.z);
    }

    /**
     * Returns the turn between two rotations as degrees about the axes they share.
     *
     * @param from the first rotation, from its own axes to the world
     * @param to the second one
     * @return the shortest turn, its length the angle
     */
    public static Vector3d turnBetween(Quaterniondc from, Quaterniondc to) {
        Quaterniond turn = from.conjugate(new Quaterniond()).mul(to);
        if (turn.w < 0.0) {
            turn.set(-turn.x, -turn.y, -turn.z, -turn.w);
        }
        Vector3d axis = new Vector3d(turn.x, turn.y, turn.z);
        double sine = axis.length();
        return sine < 1.0E-9 ? axis.zero() : axis.mul(Math.toDegrees(2.0 * Math.atan2(sine, turn.w)) / sine);
    }

    private static Quaterniond rotation(Vector3dc degrees) {
        double angle = degrees.length();
        return angle < 1.0E-9 ? new Quaterniond() : new Quaterniond().rotationAxis(Math.toRadians(angle),
                degrees.x() / angle, degrees.y() / angle, degrees.z() / angle);
    }
}
