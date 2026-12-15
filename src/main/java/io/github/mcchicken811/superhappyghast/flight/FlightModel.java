package io.github.mcchicken811.superhappyghast.flight;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

/**
 * The flight of a ghast in fly mode, as a rigid body steered like a spaceship.
 *
 * <p>The attitude is a quaternion from the body frame (x to the ghast's left, y up, z out of its face) to the world.
 * Turns apply about the body's own axes, so the ghast can loop and roll without gimbal lock. Turning and speed both
 * ease toward what the controls ask for, which gives the ghast some weight.
 */
public final class FlightModel {
    /** Fastest pitch, in degrees per tick. */
    public static final double MAX_PITCH = 3.0;

    /** Fastest yaw, in degrees per tick. */
    public static final double MAX_YAW = 3.0;

    /** Fastest roll, in degrees per tick. */
    public static final double MAX_ROLL = 4.5;

    /** Forward speed with no throttle, in blocks per tick. */
    public static final double CRUISE_SPEED = 0.15;

    /** Forward speed with the forward key held, in blocks per tick. */
    public static final double THRUST_SPEED = 0.5;

    /** Backward speed with the back key held, in blocks per tick. */
    public static final double REVERSE_SPEED = 0.25;

    /** How many times faster the ghast rises and sinks than in hover mode. */
    public static final double RISE_OVER_HOVER = 1.2;

    /** How many times faster thrust and reverse are with the boost held. */
    public static final double BOOST = 2.4;

    // As SPEED_RESPONSE, but with rockets burning, for a kick at the start.
    private static final double ROCKET_RESPONSE = 0.25;

    // Share of the gap to the wanted turn rate and velocity closed each tick.
    private static final double TURN_RESPONSE = 0.25;
    private static final double SPEED_RESPONSE = 0.12;

    private final Quaterniond attitude;
    // Degrees per tick about the body's x, y and z axes.
    private final Vector3d turnRate = new Vector3d();

    /**
     * Starts a flight.
     *
     * @param attitude the ghast's current attitude
     */
    public FlightModel(Quaterniondc attitude) {
        this.attitude = new Quaterniond(attitude).normalize();
    }

    /**
     * Returns the current attitude.
     *
     * @return the rotation from the body frame to the world
     */
    public Quaterniondc attitude() {
        return attitude;
    }

    /**
     * Turns the ghast for one tick.
     *
     * @param input the controls
     * @return how far it turned, in degrees
     */
    public double turn(FlightInput input) {
        // About x (left) a positive turn is nose down, about y (up) it is nose left, about z (forward) right side down.
        turnRate.lerp(new Vector3d(input.pitch() * MAX_PITCH, -input.yaw() * MAX_YAW, input.roll() * MAX_ROLL),
                TURN_RESPONSE);
        double degrees = turnRate.length();
        if (degrees > 1.0E-6) {
            attitude.rotateAxis(Math.toRadians(degrees), turnRate.x / degrees, turnRate.y / degrees,
                    turnRate.z / degrees).normalize();
        }
        return degrees;
    }

    /**
     * Returns the speed the controls ask for.
     *
     * @param throttle 1 forward, -1 backward, 0 to cruise
     * @param boost whether the boost is held. It boosts forward unless flying backward.
     * @return blocks per tick along the ghast's face, negative for backward
     */
    public static double speed(int throttle, boolean boost) {
        if (throttle < 0) {
            return -REVERSE_SPEED * (boost ? BOOST : 1.0);
        }
        return boost ? THRUST_SPEED * BOOST : throttle > 0 ? THRUST_SPEED : CRUISE_SPEED;
    }

    /**
     * Returns how fast a ghast rises or sinks in fly mode: {@link #RISE_OVER_HOVER} times the speed it settles at in
     * hover mode with the ascend key held.
     *
     * @param flyingSpeed the ghast's flying speed attribute
     * @return blocks per tick
     */
    public static double riseSpeed(double flyingSpeed) {
        // Vanilla's HappyGhast turns a held jump into this input, gains this much speed from it each tick, and then
        // keeps 91% of its speed.
        double input = 0.5 * 3.9 * flyingSpeed;
        double gain = input * flyingSpeed * 5.0 / 3.0;
        return RISE_OVER_HOVER * gain / (1.0 - 0.91);
    }

    /**
     * Eases a velocity toward what the controls ask for: speed along the ghast's face, and rising or sinking along its
     * own up direction, which points down when it is upside down.
     *
     * @param current the current velocity
     * @param input the controls
     * @param scale multiplies the forward speed, for ghasts with a changed flying speed
     * @param riseSpeed the speed of rising and sinking from {@link #riseSpeed}, which nothing else changes
     * @param rockets speed added by burning rockets, in the ghast's frame: left, up and forward
     * @return the velocity for this tick
     */
    public Vec3 velocity(Vec3 current, FlightInput input, double scale, double riseSpeed, Vec3 rockets) {
        Vector3d forward = attitude.transform(new Vector3d(rockets.x,
                input.rise() * riseSpeed + rockets.y,
                speed(input.throttle(), input.boost()) * scale + rockets.z));
        return current.lerp(new Vec3(forward.x, forward.y, forward.z),
                rockets.lengthSqr() > 0.0 ? ROCKET_RESPONSE : SPEED_RESPONSE);
    }
}
