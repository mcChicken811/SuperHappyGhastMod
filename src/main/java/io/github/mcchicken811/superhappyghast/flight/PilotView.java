package io.github.mcchicken811.superhappyghast.flight;

/**
 * Where the pilot's third-person camera stands, measured from their eyes in the camera's own frame.
 *
 * @param back blocks behind the eyes, against the view
 * @param up blocks above the eyes, toward the top of the screen. It lifts the crosshair clear of the pilot and the
 *     ghast.
 */
public record PilotView(double back, double up) {
    // In ghast widths. Judged by eye: the ghast fits between the crosshair and the hotbar at the default field of view.
    private static final double BACK = 4.5;
    private static final double UP = 0.625;

    /**
     * Returns the view that shows a whole ghast below the crosshair.
     *
     * @param width the ghast's width in blocks
     * @return where to put the camera
     */
    public static PilotView of(double width) {
        return new PilotView(width * BACK, width * UP);
    }

    /**
     * Returns a view on the way from vanilla's, which is straight behind the eyes, to this one.
     *
     * @param vanillaBack how far back vanilla puts the camera
     * @param progress how far along, from 0 to 1
     * @return the view at that moment
     */
    public PilotView from(double vanillaBack, double progress) {
        return new PilotView(vanillaBack + (back - vanillaBack) * progress, up * progress);
    }
}
