package io.github.mcchicken811.superhappyghast.charge;

/**
 * Read-only view of a charge, for display. The HUD's charge bar draws any indicator, so other charged abilities can
 * reuse it.
 */
public interface ChargeIndicator {
    /**
     * Returns how charged the control is.
     *
     * @return a value from 0 (empty) to 1 (full)
     */
    float charge();

    /**
     * Reports whether the control is waiting before it can charge again.
     *
     * @return true during the cooldown after a release
     */
    boolean coolingDown();

    /**
     * Reports whether there is anything to show: a charge in progress or a cooldown.
     *
     * @return true while charging or cooling down
     */
    default boolean active() {
        return charge() > 0.0F || coolingDown();
    }
}
