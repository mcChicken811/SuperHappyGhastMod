package io.github.mcchicken811.superhappyghast.flight;

/**
 * Finds the nearest place for the pilot's camera from which the whole ghast and its build are on screen. While hovering,
 * the middle of the screen, where the pilot aims, is free. In fly mode the middle of the ghast and its build is there
 * instead, as {@link #centred} says.
 *
 * <p>While hovering, usually everything goes below the crosshair. A build that would need a distant camera for that, such as a tower,
 * goes beside it instead. When even {@link #FARTHEST} blocks aren't enough, the free middle comes first, then the near
 * and lower end, where the ghast is, and the far ends of the build leave the screen.
 *
 * <p>Each limit on where the camera can stand moves in proportion to its distance, so what matters about all the points
 * is a few extremes, and the distance follows without searching.
 */
public final class PilotFraming {
    /** The furthest the camera goes to fit a build, in blocks. */
    public static final double FARTHEST = 64.0;

    /** How many times the distance of a bare ghast the camera takes before beside is considered. */
    public static final double COMFORTABLE = 1.7;

    /** Share of half the screen's height that stays free on each side of the crosshair. */
    public static final double CLEAR = 0.15;

    // Share of half the screen's height and width to use, short of the edges.
    private static final double USED = 0.95;
    // A build that just changed sides must shrink this much before it changes back.
    private static final double RETURN = 0.875;
    // Beside has to be this much nearer than below.
    private static final double WORTH_IT = 0.8;
    // Blocks that one side has to be better by to take over from the other.
    private static final double KEEP = 0.5;
    // Blocks between the camera and the nearest point.
    private static final double ROOM = 3.0;

    /** Where the ghast and its build are on screen. */
    public enum Side {
        /** Below the crosshair. */
        BELOW,
        /** Left of the crosshair, with the camera to the right. */
        LEFT,
        /** Right of the crosshair, with the camera to the left. */
        RIGHT
    }

    // Blocks per block of depth, from the middle of the screen: to the edge of the free middle, and to each usable edge.
    private final double clear;
    private final double top;
    private final double bottom;
    private final double side;

    // The extremes of the points so far, at no distance.
    private double highest = Double.NEGATIVE_INFINITY;
    private double highestInView = Double.NEGATIVE_INFINITY;
    private double lowest = Double.POSITIVE_INFINITY;
    private double rightmost = Double.NEGATIVE_INFINITY;
    private double rightmostInView = Double.NEGATIVE_INFINITY;
    private double leftmost = Double.POSITIVE_INFINITY;
    private double leftmostInView = Double.POSITIVE_INFINITY;
    private double nearest = Double.NEGATIVE_INFINITY;

    /**
     * Starts with an empty screen.
     *
     * @param fov the vertical field of view in degrees
     * @param aspect the screen's width divided by its height
     * @param hud the share of the screen's height that the hotbar and the bars above it cover
     */
    public PilotFraming(double fov, double aspect, double hud) {
        double half = Math.tan(Math.toRadians(fov) / 2.0);
        clear = CLEAR * half;
        top = USED * half;
        // On a tiny screen the hotbar can cover most of it, but something has to fit.
        bottom = Math.max(1.0 - 2.0 * hud, 2.0 * CLEAR) * half;
        side = USED * half * aspect;
    }

    /**
     * Adds a point to show.
     *
     * @param right blocks from the pilot's eyes toward the right of the screen
     * @param up blocks toward the top of the screen
     * @param back blocks toward the camera
     */
    public void add(double right, double up, double back) {
        highest = Math.max(highest, up - clear * back);
        highestInView = Math.max(highestInView, up + top * back);
        lowest = Math.min(lowest, up - bottom * back);
        rightmost = Math.max(rightmost, right - clear * back);
        rightmostInView = Math.max(rightmostInView, right + side * back);
        leftmost = Math.min(leftmost, right + clear * back);
        leftmostInView = Math.min(leftmostInView, right - side * back);
        nearest = Math.max(nearest, back);
    }

    /**
     * Returns how far back the camera has to stand to fit everything.
     *
     * @param where where the ghast goes
     * @return the distance in blocks, without a limit
     */
    public double distance(Side where) {
        double fits = switch (where) {
            case BELOW -> Math.max((highest - lowest) / (bottom - clear),
                    (rightmostInView - leftmostInView) / (2.0 * side));
            case LEFT -> Math.max(fitsBeside(), (rightmost - leftmostInView) / (side - clear));
            case RIGHT -> Math.max(fitsBeside(), (rightmostInView - leftmost) / (side - clear));
        };
        return Math.max(fits, closest());
    }

    private double fitsBeside() {
        return (highestInView - lowest) / (top + bottom);
    }

    /**
     * Chooses where the ghast goes on screen.
     *
     * @param before where it is now
     * @param usual the distance that shows a bare ghast below the crosshair on the same screen
     * @return below the crosshair unless that takes a distant camera and beside is clearly nearer
     */
    public Side choose(Side before, double usual) {
        double below = distance(Side.BELOW);
        boolean isBelow = before == Side.BELOW;
        if (below <= usual * (isBelow ? COMFORTABLE : COMFORTABLE * RETURN)) {
            return Side.BELOW;
        }
        // Both sides need about the same distance, so take the one for which the camera moves across less. A build in
        // the middle keeps the side it has.
        double less = -leftmost - rightmost + (before == Side.RIGHT ? -KEEP : KEEP);
        Side beside = less >= 0.0 ? Side.LEFT : Side.RIGHT;
        return Math.max(usual, distance(beside)) < below * (isBelow ? WORTH_IT : WORTH_IT / RETURN) ? beside : Side.BELOW;
    }

    /**
     * Returns where to put the camera.
     *
     * @param where where the ghast goes
     * @param atLeast the least distance, so looking around doesn't bring the camera closer
     * @return the place
     */
    public PilotView view(Side where, double atLeast) {
        double back = Math.min(Math.max(atLeast, distance(where)), FARTHEST);
        // Below these, the lowest points are behind the hotbar. Above these, the highest leave the screen.
        double lowestUp = highestInView - top * back;
        double highestUp = lowest + bottom * back;
        double freeLeft = leftmostInView + side * back;
        double freeRight = rightmostInView - side * back;
        if (where == Side.BELOW) {
            double right = freeRight > freeLeft ? (freeRight + freeLeft) / 2.0 : Math.clamp(0.0, freeRight, freeLeft);
            return new PilotView(right, highest + clear * back, back);
        }
        double right = where == Side.LEFT ? rightmost + clear * back : leftmost - clear * back;
        // If the height doesn't fit, the lower end stays, because the ghast is there.
        double up = lowestUp > highestUp ? highestUp : Math.clamp(clear * back, lowestUp, highestUp);
        return new PilotView(right, up, back);
    }

    /**
     * Moves the camera nearer or further than where it fits everything. The pilot stays at the same place on screen and the
     * middle stays free, but from nearer the ends of the ghast and its build leave the screen.
     *
     * @param where where the ghast goes
     * @param fitting the place that fits it, from {@link #view}
     * @param zoom what to multiply the distance by
     * @return the place
     */
    public PilotView zoomed(Side where, PilotView fitting, double zoom) {
        double back = Math.min(fitting.back() * zoom, FARTHEST);
        double share = back / fitting.back();
        double right = switch (where) {
            case BELOW -> fitting.right() * share;
            case LEFT -> rightmost + clear * back;
            case RIGHT -> leftmost - clear * back;
        };
        return new PilotView(right, where == Side.BELOW ? highest + clear * back : fitting.up() * share, back);
    }

    /**
     * Returns how far back the camera has to stand to fit everything around a point in the middle of the screen.
     *
     * @param right blocks from the pilot's eyes to that point, toward the right of the screen
     * @param up blocks toward the top of the screen
     * @return the distance in blocks, without a limit
     */
    public double distanceAround(double right, double up) {
        double across = Math.max(rightmostInView - right, right - leftmostInView) / side;
        double upright = Math.max((highestInView - up) / top, (up - lowest) / bottom);
        return Math.max(closest(), Math.max(across, upright));
    }

    /**
     * Returns how near the camera can come from straight behind without entering the ghast or its build.
     *
     * @return the distance in blocks
     */
    public double closest() {
        return nearest + ROOM;
    }

    /**
     * Puts a point in the middle of the screen, with the camera straight behind it.
     *
     * @param right blocks from the pilot's eyes to that point, toward the right of the screen
     * @param up blocks toward the top of the screen
     * @param back the distance wanted. The camera stays out of the build and within {@link #FARTHEST}.
     * @return the place
     */
    public PilotView centred(double right, double up, double back) {
        return new PilotView(right, up, Math.min(Math.max(back, closest()), FARTHEST));
    }
}
