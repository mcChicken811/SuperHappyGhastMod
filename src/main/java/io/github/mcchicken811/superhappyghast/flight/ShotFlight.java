package io.github.mcchicken811.superhappyghast.flight;

import net.minecraft.world.phys.Vec3;

/**
 * How a ghast's shot travels, for aiming ahead of a moving mob. Every form's projectile moves like a vanilla fireball:
 * each tick it gains {@value #ACCELERATION} along its path and keeps {@value #DRAG} of its speed.
 */
public final class ShotFlight {
    /** Speed a fireball starts with and gains each tick, before drag. */
    public static final double ACCELERATION = 0.1;

    /** Share of its speed a fireball keeps each tick. */
    public static final double DRAG = 0.95;

    /** Longest flight to aim ahead for, in ticks. Enough to cover the full aiming range. */
    public static final int MAX_TICKS = 120;

    // The speed at which a tick's gain and drag balance.
    private static final double TOP_SPEED = ACCELERATION * DRAG / (1.0 - DRAG);

    private ShotFlight() {}

    /**
     * Returns the extra speed that keeps a shot ahead of the ghast that fired it. Fireballs start slowly, so a boosting
     * ghast would otherwise fly into its own.
     *
     * @param movement the ghast's movement per tick
     * @param direction the shot's direction
     * @return enough for the shot to keep pace along the ghast's path, or 0 if it leaves that path anyway
     */
    public static double carriedSpeed(Vec3 movement, Vec3 direction) {
        double along = movement.dot(direction);
        // An angled shot makes less headway along the path, so it needs more speed. Limit that for wide angles.
        return along <= 0.0 ? 0.0 : Math.min(movement.lengthSqr() / along, 2.0 * movement.length());
    }

    /**
     * Returns how far a shot gets.
     *
     * @param ticks the time since it was fired
     * @param carried the extra speed it was fired with
     * @return the distance in blocks
     */
    public static double distance(double ticks, double carried) {
        // The speed closes a fixed share of its gap to the top speed every tick.
        double gap = ACCELERATION + carried - TOP_SPEED;
        return TOP_SPEED * ticks + gap * DRAG * (1.0 - Math.pow(DRAG, ticks)) / (1.0 - DRAG);
    }

    /**
     * Returns where to aim so a shot and a moving target arrive together, if the target keeps its course.
     *
     * @param from where the shot starts
     * @param target where the target is now
     * @param velocity the target's movement per tick
     * @param ghastMovement the shooting ghast's movement per tick
     * @return the meeting point, or the target's present place if the shot can't catch it in {@link #MAX_TICKS}
     */
    public static Vec3 meetingPoint(Vec3 from, Vec3 target, Vec3 velocity, Vec3 ghastMovement) {
        if (velocity.lengthSqr() < 1.0E-6) {
            return target;
        }
        double before = 0.0;
        for (int tick = 1; tick <= MAX_TICKS; tick++) {
            if (lead(from, target, velocity, ghastMovement, tick) >= 0.0) {
                // It arrives during this tick. Narrow down when.
                double after = tick;
                for (int i = 0; i < 12; i++) {
                    double middle = (before + after) / 2.0;
                    if (lead(from, target, velocity, ghastMovement, middle) >= 0.0) {
                        after = middle;
                    } else {
                        before = middle;
                    }
                }
                return target.add(velocity.scale(after));
            }
            before = tick;
        }
        return target;
    }

    // How far past the target a shot aimed at its place at that time would be.
    private static double lead(Vec3 from, Vec3 target, Vec3 velocity, Vec3 ghastMovement, double ticks) {
        Vec3 path = target.add(velocity.scale(ticks)).subtract(from);
        return distance(ticks, carriedSpeed(ghastMovement, path.normalize())) - path.length();
    }
}
