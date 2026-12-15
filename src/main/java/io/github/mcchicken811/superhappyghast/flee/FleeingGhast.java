package io.github.mcchicken811.superhappyghast.flee;

/** Implemented by every Happy Ghast through a mixin, to hold its flee attitude. */
public interface FleeingGhast {
    /**
     * Returns this side's attitude for the ghast.
     *
     * @return the attitude, inactive unless the ghast is fleeing or levelling out
     */
    FleeAttitude superhappyghast$fleeAttitude();
}
