package io.github.mcchicken811.superhappyghast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A dragon fireball scaled by a {@link FireballStrength}. On impact it leaves a lingering cloud of dragon's breath,
 * which players can bottle, as the Ender Dragon's fireball does. It extends the shared projectile base rather than
 * vanilla's dragon fireball, whose impact always spawns a fixed-size cloud.
 *
 * <p>The strength's size scales the fireball and the cloud. Its explosion power decides how harmful the cloud is:
 * none leaves a harmless cloud, below 2 gives Instant Damage I, and 2 or more gives Instant Damage II as vanilla does.
 */
public class ChargedDragonFireball extends AbstractHurtingProjectile implements SizedProjectile {
    // The Ender Dragon's cloud starts at this radius and grows to SPREAD_RADIUS over its life.
    private static final float VANILLA_RADIUS = 3.0F;
    private static final float SPREAD_RADIUS = 7.0F;
    private static final int CLOUD_TICKS = 600;
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(ChargedDragonFireball.class, EntityDataSerializers.FLOAT);

    private float explosionPower = FireballStrength.VANILLA.explosionPower();

    /**
     * Creates a dragon fireball for loading or for spawning on a client.
     *
     * @param type the registered entity type
     * @param level the level it belongs to
     */
    public ChargedDragonFireball(EntityType<? extends ChargedDragonFireball> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a dragon fireball launched by a mob. It starts at the owner's feet.
     *
     * @param level the level to spawn in
     * @param owner the mob credited with the shot
     * @param direction the flight direction
     * @param strength how big and harmful it is
     */
    public ChargedDragonFireball(Level level, LivingEntity owner, Vec3 direction, FireballStrength strength) {
        super(SuperHappyGhastEntities.CHARGED_DRAGON_FIREBALL, owner, direction, level);
        setStrength(strength);
    }

    /**
     * Changes the size and cloud strength.
     *
     * @param strength the new strength
     */
    public void setStrength(FireballStrength strength) {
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
    protected ParticleOptions getTrailParticle() {
        return PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F);
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        float radius = VANILLA_RADIUS * size();
        AreaEffectCloud cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
        if (getOwner() instanceof LivingEntity owner) {
            cloud.setOwner(owner);
        }
        cloud.setCustomParticle(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F));
        cloud.setRadius(radius);
        cloud.setDuration(CLOUD_TICKS);
        cloud.setRadiusPerTick((SPREAD_RADIUS * size() - radius) / CLOUD_TICKS);
        cloud.setPotionDurationScale(0.25F);
        if (explosionPower > 0.0F) {
            cloud.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, explosionPower >= 2.0F ? 1 : 0));
        }
        level.levelEvent(2006, blockPosition(), isSilent() ? -1 : 1);
        level.addFreshEntity(cloud);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Size", size());
        output.putFloat("ExplosionPower", explosionPower);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setStrength(new FireballStrength(Math.max(input.getFloatOr("Size", 1.0F), 0.1F), 0.0F,
                Math.max(input.getFloatOr("ExplosionPower", FireballStrength.VANILLA.explosionPower()), 0.0F)));
    }
}
