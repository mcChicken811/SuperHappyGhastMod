package io.github.mcchicken811.superhappyghast;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An explosive fireball whose size, impact damage and explosion come from a {@link FireballStrength}.
 *
 * <p>It behaves like vanilla's large fireball, which hard-codes those values. Clients receive the size so they can
 * draw and collide with it at the right scale.
 */
public class ChargedFireball extends Fireball implements SizedProjectile {
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(ChargedFireball.class, EntityDataSerializers.FLOAT);

    private float impactDamage = FireballStrength.VANILLA.impactDamage();
    private float explosionPower = FireballStrength.VANILLA.explosionPower();

    /**
     * Creates a fireball for loading or for spawning on a client.
     *
     * @param type the registered entity type
     * @param level the level it belongs to
     */
    public ChargedFireball(EntityType<? extends ChargedFireball> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a fireball launched by a mob. It starts at the owner's feet. Move it before adding it to the level.
     *
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength how big and harmful the fireball is
     */
    public ChargedFireball(Level level, LivingEntity owner, Vec3 direction, FireballStrength strength) {
        this(SuperHappyGhastEntities.CHARGED_FIREBALL, level, owner, direction, strength);
    }

    /**
     * Creates a fireball of a subclass's type launched by a mob.
     *
     * @param type the subclass's registered entity type
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength how big and harmful the fireball is
     */
    protected ChargedFireball(EntityType<? extends ChargedFireball> type, Level level, LivingEntity owner,
            Vec3 direction, FireballStrength strength) {
        super(type, owner, direction, level);
        setStrength(strength);
    }

    /**
     * Returns the current strength.
     *
     * @return the size, impact damage and explosion power
     */
    public FireballStrength strength() {
        return new FireballStrength(size(), impactDamage, explosionPower);
    }

    /**
     * Changes the strength and resizes the hitbox around its bottom centre.
     *
     * @param strength the new strength
     */
    public void setStrength(FireballStrength strength) {
        impactDamage = strength.impactDamage();
        explosionPower = strength.explosionPower();
        entityData.set(DATA_SIZE, strength.size());
    }

    @Override
    public float size() {
        return entityData.get(DATA_SIZE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SIZE, FireballStrength.VANILLA.size());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_SIZE.equals(accessor)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(size());
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel serverLevel) {
            explode(serverLevel);
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (level() instanceof ServerLevel serverLevel) {
            Entity target = hitResult.getEntity();
            DamageSource source = damageSources().fireball(this, getOwner());
            target.hurtServer(serverLevel, source, impactDamage);
            EnchantmentHelper.doPostAttackEffects(serverLevel, target, source);
        }
    }

    @Override
    public void killFromHeight() {
        if (level() instanceof ServerLevel serverLevel) {
            explode(serverLevel);
        }
        super.killFromHeight();
    }

    /**
     * Explodes on impact with the strength's power, setting fire where mob griefing allows, as vanilla does.
     * Subclasses can change what the explosion leaves behind.
     *
     * @param level the level to explode in
     */
    protected void explode(ServerLevel level) {
        if (explosionPower > 0.0F) {
            boolean grief = level.getGameRules().get(GameRules.MOB_GRIEFING);
            level.explode(this, getX(), getY(), getZ(), explosionPower, grief, Level.ExplosionInteraction.MOB);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Size", size());
        output.putFloat("ImpactDamage", impactDamage);
        output.putFloat("ExplosionPower", explosionPower);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        FireballStrength vanilla = FireballStrength.VANILLA;
        setStrength(new FireballStrength(Math.max(input.getFloatOr("Size", vanilla.size()), 0.1F),
                Math.max(input.getFloatOr("ImpactDamage", vanilla.impactDamage()), 0.0F),
                Math.max(input.getFloatOr("ExplosionPower", vanilla.explosionPower()), 0.0F)));
    }
}
