package io.github.mcchicken811.superhappyghast.flee;

/**
 * The pilot's flee controls for one tick.
 *
 * @param pitch nose down, -1 to 1
 * @param yaw nose right, -1 to 1
 * @param roll right side down, -1 to 1
 * @param throttle 1 to speed up forward, -1 to fly backward, 0 to cruise
 * @param boost whether the speed boost is held
 */
public record FleeInput(double pitch, double yaw, double roll, int throttle, boolean boost) {
    /** Cruising straight ahead. */
    public static final FleeInput CRUISE = new FleeInput(0.0, 0.0, 0.0, 0, false);
}
