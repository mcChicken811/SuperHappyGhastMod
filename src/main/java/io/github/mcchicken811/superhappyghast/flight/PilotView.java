package io.github.mcchicken811.superhappyghast.flight;

/**
 * Where the pilot's third-person camera stands, measured from their eyes in the camera's own frame.
 *
 * @param right blocks toward the right of the screen
 * @param up blocks toward the top of the screen
 * @param back blocks behind the eyes, against the view
 */
public record PilotView(double right, double up, double back) {
    /**
     * Returns a view part of the way from this one to another.
     *
     * @param goal the other view
     * @param share how far to go, from 0 to 1
     * @return the view in between
     */
    public PilotView toward(PilotView goal, double share) {
        return new PilotView(right + (goal.right - right) * share, up + (goal.up - up) * share,
                back + (goal.back - back) * share);
    }
}
