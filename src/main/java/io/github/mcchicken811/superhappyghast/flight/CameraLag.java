package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * How far something trails behind what it follows. At every moment it closes a share of the gap in proportion to the gap,
 * so it starts and stops softly and never swings past.
 *
 * <p>What it follows moves once a tick and is drawn moving evenly in between. This works out the gap at any moment of that
 * movement exactly, so the result is smooth and doesn't depend on the frame rate.
 */
public final class CameraLag {
    // How sharply the gap stops growing at the limit. Well below it, the gap is as if there were none.
    private static final double SHARPNESS = 4.0;

    private final double ticks;
    private final double limit;
    private final Vector3d start = new Vector3d();
    private final Vector3d moved = new Vector3d();

    /**
     * Starts with no gap.
     *
     * @param ticks the ticks it takes to close about two thirds of a gap. Behind a steady movement, the gap is this many
     *     ticks of it.
     * @param limit the largest gap
     */
    public CameraLag(double ticks, double limit) {
        this.ticks = ticks;
        this.limit = limit;
    }

    /**
     * Goes on to the next tick.
     *
     * @param movement how far what it follows moves during that tick
     */
    public void tick(Vector3dc movement) {
        start.set(unlimited(1.0));
        moved.set(movement);
    }

    /** Closes the gap at once. */
    public void reset() {
        start.zero();
        moved.zero();
    }

    /**
     * Returns the gap.
     *
     * @param partialTick the fraction of the current tick
     * @return from what it follows to where it is
     */
    public Vector3d at(double partialTick) {
        Vector3d gap = unlimited(partialTick);
        return gap.div(Math.pow(1.0 + Math.pow(gap.length() / limit, SHARPNESS), 1.0 / SHARPNESS));
    }

    private Vector3d unlimited(double partialTick) {
        double left = Math.exp(-partialTick / ticks);
        return new Vector3d(start).mul(left).sub(moved.x * ticks * (1.0 - left), moved.y * ticks * (1.0 - left),
                moved.z * ticks * (1.0 - left));
    }
}
