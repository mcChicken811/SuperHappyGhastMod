package io.github.mcchicken811.superhappyghast;

/** A projectile whose hitbox and model scale with a size that clients receive. */
public interface SizedProjectile {
    /**
     * Returns the scale shared with clients.
     *
     * @return the size, where 1 is the vanilla projectile's size
     */
    float size();
}
