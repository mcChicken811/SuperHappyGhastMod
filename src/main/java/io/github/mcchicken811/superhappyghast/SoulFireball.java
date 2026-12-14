package io.github.mcchicken811.superhappyghast;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A blue soul fire fireball, fired by a bone ghast. It hits and explodes like a {@link ChargedFireball} but burns
 * with soul fire: it trails soul flames and does not show the orange burning overlay.
 */
public class SoulFireball extends ChargedFireball {
    /**
     * Creates a soul fireball for loading or for spawning on a client.
     *
     * @param type the registered entity type
     * @param level the level it belongs to
     */
    public SoulFireball(EntityType<? extends SoulFireball> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a soul fireball launched by a mob. It starts at the owner's feet.
     *
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength how big and harmful it is
     */
    public SoulFireball(Level level, LivingEntity owner, Vec3 direction, FireballStrength strength) {
        super(SuperHappyGhastEntities.SOUL_FIREBALL, level, owner, direction, strength);
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SOUL_FIRE_FLAME;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
