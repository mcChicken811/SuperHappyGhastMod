package io.github.mcchicken811.superhappyghast.flight;

/**
 * The size of the circle around the flight cursor. A mob inside the circle draws the aim onto itself. Scrolling resizes
 * it, by steps that grow with the square root of its radius: fine when small, quicker when large.
 *
 * <p>Sizes are shares of the screen's height, so the circle covers the same view at any window size or GUI scale.
 */
public final class AimCircle {
    /** Smallest radius, for picking a target precisely. */
    public static final double MIN_RADIUS = 0.025;

    /** Radius until the player scrolls. */
    public static final double DEFAULT_RADIUS = 0.045;

    /** Largest radius. At the cursor's limit it reaches the top or bottom of the screen. */
    public static final double MAX_RADIUS = 0.2;

    /** Growth per notch of the mouse wheel, as a multiple of the square root of the radius. */
    public static final double GROWTH = 0.04;

    private double radius = DEFAULT_RADIUS;

    /** Creates a circle of the default size. */
    public AimCircle() {}

    /**
     * Returns the radius.
     *
     * @return the radius as a share of the screen's height
     */
    public double radius() {
        return radius;
    }

    /**
     * Resizes the circle. The radius grows at {@link #GROWTH} times its square root per notch, so its square root
     * changes evenly. Scrolling back by the same amount therefore restores the size, unless it met a limit.
     *
     * @param notches how far the wheel turned, positive to enlarge. Trackpads send fractions.
     */
    public void scroll(double notches) {
        double root = Math.clamp(Math.sqrt(radius) + notches * GROWTH / 2.0, Math.sqrt(MIN_RADIUS),
                Math.sqrt(MAX_RADIUS));
        radius = root * root;
    }
}
