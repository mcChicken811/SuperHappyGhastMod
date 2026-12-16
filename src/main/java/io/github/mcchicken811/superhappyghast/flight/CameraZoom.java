package io.github.mcchicken811.superhappyghast.flight;

/** How much nearer or further than usual the pilot wants their third-person camera, set with the mouse wheel. */
public final class CameraZoom {
    /** The nearest, as a share of the usual distance. */
    public static final double NEAREST = 0.35;

    /** The furthest, as a multiple of the usual distance. */
    public static final double FARTHEST = 2.5;

    // Natural logarithm of how much one notch changes the distance: about an eighth.
    private static final double STEP = 0.12;

    private double factor = 1.0;

    /** Creates a camera at its usual distance. */
    public CameraZoom() {}

    /**
     * Zooms in or out. Equal scrolls change the distance in equal proportion, and scrolling back undoes them.
     *
     * @param amount notches or parts of them, positive to zoom in
     * @param usual the usual distance in blocks, so scrolling stops where the camera does
     * @param closest the nearest the camera can come, in blocks, for the same reason
     */
    public void scroll(double amount, double usual, double closest) {
        factor = Math.clamp(factor * Math.exp(-STEP * amount), Math.clamp(closest / usual, NEAREST, 1.0),
                Math.max(1.0, Math.min(FARTHEST, PilotFraming.FARTHEST / usual)));
    }

    /**
     * Returns what to multiply the usual distance by.
     *
     * @return the multiple, 1 for the usual distance
     */
    public double factor() {
        return factor;
    }
}
