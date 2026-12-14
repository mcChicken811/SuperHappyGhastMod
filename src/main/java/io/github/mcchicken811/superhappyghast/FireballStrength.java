package io.github.mcchicken811.superhappyghast;

import net.minecraft.util.Mth;

/**
 * How big and how harmful a {@link ChargedFireball} is.
 *
 * <p>A vanilla Ghast fireball corresponds to {@link #VANILLA}: size 1, 6 impact damage and explosion power 1.
 *
 * @param size scale of the fireball's hitbox and model, where 1 is the vanilla size
 * @param impactDamage damage dealt to an entity the fireball hits directly
 * @param explosionPower radius of the explosion on impact, where 0 makes no explosion
 */
public record FireballStrength(float size, float impactDamage, float explosionPower) {
    /** The strength of a vanilla Ghast fireball. */
    public static final FireballStrength VANILLA = new FireballStrength(1.0F, 6.0F, 1.0F);

    /**
     * Validates the values.
     *
     * @throws IllegalArgumentException if the size is not positive or a harm value is negative
     */
    public FireballStrength {
        if (!(size > 0.0F) || !(impactDamage >= 0.0F) || !(explosionPower >= 0.0F)) {
            throw new IllegalArgumentException("Invalid fireball strength: " + size + ", " + impactDamage + ", "
                    + explosionPower);
        }
    }

    /**
     * Interpolates between this strength and another.
     *
     * @param other the strength at {@code progress} 1
     * @param progress how far to move toward {@code other}, clamped to 0..1
     * @return the blended strength
     */
    public FireballStrength lerp(FireballStrength other, float progress) {
        float t = Math.clamp(progress, 0.0F, 1.0F);
        return new FireballStrength(Mth.lerp(t, size, other.size), Mth.lerp(t, impactDamage, other.impactDamage),
                Mth.lerp(t, explosionPower, other.explosionPower));
    }
}
