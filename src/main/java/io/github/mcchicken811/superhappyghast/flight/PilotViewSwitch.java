package io.github.mcchicken811.superhappyghast.flight;

import org.jspecify.annotations.Nullable;

/**
 * Switches a pilot's view when they take the front seat, and back to what it was when they leave it. Changes they make
 * in between are theirs to make and aren't remembered.
 *
 * @param <V> the kind of view
 */
public final class PilotViewSwitch<V> {
    private final V pilotView;
    private boolean piloting;
    private @Nullable V before;

    /**
     * Creates a switch.
     *
     * @param pilotView the view for piloting
     */
    public PilotViewSwitch(V pilotView) {
        this.pilotView = pilotView;
    }

    /**
     * Follows the player for a tick.
     *
     * @param nowPiloting whether they sit in the pilot's seat
     * @param enabled whether to switch the view when they sit down. Turning this off later still restores their view.
     * @param current the view now
     * @return the view to change to, or null to leave it alone
     */
    public @Nullable V update(boolean nowPiloting, boolean enabled, V current) {
        if (nowPiloting == piloting) {
            return null;
        }
        piloting = nowPiloting;
        if (nowPiloting) {
            before = enabled ? current : null;
            return enabled ? pilotView : null;
        }
        V restored = before;
        before = null;
        return restored;
    }
}
