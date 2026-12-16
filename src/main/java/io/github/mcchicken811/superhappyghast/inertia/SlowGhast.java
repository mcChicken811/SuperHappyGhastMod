package io.github.mcchicken811.superhappyghast.inertia;

import net.minecraft.world.phys.Vec3;

/** Implemented by every Happy Ghast. Remembers movement that vanilla drops as too slow to matter. */
public interface SlowGhast {
    /**
     * Returns how the ghast moved when this tick's movement began.
     *
     * @return its movement in blocks per tick
     */
    Vec3 superhappyghast$movementBefore();
}
