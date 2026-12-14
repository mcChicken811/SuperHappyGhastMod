package io.github.mcchicken811.superhappyghast.form;

import io.github.mcchicken811.superhappyghast.FireballStrength;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.Vec3;

/** Creates the projectile a ghast form fires. The caller positions it and adds it to the level. */
@FunctionalInterface
public interface ShotFactory {
    /**
     * Creates an unspawned projectile.
     *
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength the size and harm chosen from the charge
     * @return the projectile, not yet added to the level
     */
    AbstractHurtingProjectile create(ServerLevel level, LivingEntity owner, Vec3 direction, FireballStrength strength);
}
