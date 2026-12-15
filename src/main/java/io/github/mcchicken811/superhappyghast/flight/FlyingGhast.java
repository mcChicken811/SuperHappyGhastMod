package io.github.mcchicken811.superhappyghast.flight;

/** Implemented by every Happy Ghast through a mixin, to hold its flight attitude. */
public interface FlyingGhast {
    /**
     * Returns this side's attitude for the ghast.
     *
     * @return the attitude, inactive unless the ghast is flying or levelling out
     */
    FlightAttitude superhappyghast$flightAttitude();
}
