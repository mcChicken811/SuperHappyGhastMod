package io.github.mcchicken811.superhappyghast.form;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

/**
 * Makes an unridden adult Happy Ghast float toward a nearby player holding its food. It prefers the player who rode
 * it longest in the last {@value RideHistory#WINDOW_MINUTES} minutes.
 *
 * <p>Unlike vanilla's tempt goal for adult Happy Ghasts, it also works while the ghast wears a harness.
 */
public final class FavouriteRiderTemptGoal extends TemptGoal.ForNonPathfinders {
    // Vanilla stops adult Happy Ghasts this far from the player who tempts them.
    private static final double STOP_DISTANCE = 7.0;

    private final HappyGhast ghast;

    /**
     * Creates the goal.
     *
     * @param ghast the ghast that follows
     */
    public FavouriteRiderTemptGoal(HappyGhast ghast) {
        super(ghast, 1.0, GhastFeeding::isFood, false, STOP_DISTANCE);
        this.ghast = ghast;
    }

    @Override
    public boolean canUse() {
        if (ghast.isBaby() || ghast.isVehicle() || ghast.isLeashed()) {
            return false;
        }
        player = GhastFeeding.favouriteFoodHolder(ghast, ghast.getAttributeValue(Attributes.TEMPT_RANGE));
        return player != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }
}
