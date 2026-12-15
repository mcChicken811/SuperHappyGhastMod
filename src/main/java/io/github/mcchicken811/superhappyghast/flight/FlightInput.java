package io.github.mcchicken811.superhappyghast.flight;

/**
 * The pilot's fly controls for one tick.
 *
 * @param pitch nose down, -1 to 1
 * @param yaw nose right, -1 to 1
 * @param roll right side down, -1 to 1
 * @param throttle 1 to speed up forward, -1 to fly backward, 0 to cruise
 * @param rise 1 to move along the ghast's own up direction, -1 down, 0 neither
 * @param boost whether the speed boost is held
 */
public record FlightInput(double pitch, double yaw, double roll, int throttle, int rise, boolean boost) {
    /** Cruising straight ahead. */
    public static final FlightInput CRUISE = new FlightInput(0.0, 0.0, 0.0, 0, 0, false);
}
