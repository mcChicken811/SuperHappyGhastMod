package io.github.mcchicken811.superhappyghast.shield;

import io.github.mcchicken811.superhappyghast.ChargedFireball;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.mixin.AbstractArrowAccessor;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Mounted shields on Happy Ghasts: storage, raising, deflecting projectiles and blocking other attacks.
 *
 * <p>While the pilot holds the shields up, a projectile that reaches the ghast from the side of a mounted shield
 * bounces back as it would off a breeze, through vanilla's {@link ProjectileDeflection}. The shield plays its block
 * sound and loses durability by vanilla's shield formula, and all shields share a short cooldown.
 *
 * <p>Everything else that a player's shield blocks goes through vanilla's own damage code, {@code
 * LivingEntity.applyItemBlocking}, which asks the ghast for the item it blocks with. Attacks that would disable a player's
 * shield wear down {@link ShieldHealth} instead, until the shields break.
 */
public final class GhastShields {
    /** Items that fit the shield slots. Data packs can extend it. */
    public static final TagKey<Item> SHIELDS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast_shields"));

    /** The mounted shields, saved with the ghast and synced to every client that sees it. */
    public static final AttachmentType<ShieldMounts> MOUNTS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shields"),
            builder -> builder.initializer(() -> ShieldMounts.EMPTY)
                    .persistent(ShieldMounts.CODEC)
                    .syncWith(ShieldMounts.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Whether the shields are raised, synced for drawing. Not saved, so shields load lowered. */
    public static final AttachmentType<ShieldGuard> GUARD = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shield_guard"),
            builder -> builder.initializer(() -> ShieldGuard.LOWERED)
                    .syncWith(ShieldGuard.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** What the shields can still take before they break. Not saved, as vanilla doesn't save a disabled shield either. */
    public static final AttachmentType<ShieldHealth> HEALTH = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shield_health"),
            builder -> builder.initializer(() -> ShieldHealth.FULL)
                    .syncWith(ShieldHealth.STREAM_CODEC, AttachmentSyncPredicate.all()));

    // Server thread only. Who holds each ghast's shields up, so a new pilot doesn't inherit them. Stays while the shields are
    // broken, so they go up again by themselves if the pilot still holds the key.
    private static final Map<HappyGhast, UUID> RAISED_BY = new WeakHashMap<>();

    private GhastShields() {}

    /** Registers the attachments and the raise request. */
    public static void register() {
        RaiseShieldsPayload.register();
    }

    /**
     * Returns a ghast's mounted shields.
     *
     * @param ghast the ghast
     * @return its shields
     */
    public static ShieldMounts mounts(HappyGhast ghast) {
        return ghast.getAttachedOrElse(MOUNTS, ShieldMounts.EMPTY);
    }

    /**
     * Replaces one mounted shield.
     *
     * @param ghast the ghast, on the server
     * @param slot the slot, which must be {@link ShieldSide#mountable} unless the stack is empty
     * @param stack the shield, or an empty stack
     * @throws IllegalArgumentException for a shield in front of the mouth
     */
    public static void setShield(HappyGhast ghast, int slot, ItemStack stack) {
        if (!ShieldSide.mountable(slot) && !stack.isEmpty()) {
            throw new IllegalArgumentException("No shield can go in front of the mouth");
        }
        ghast.setAttached(MOUNTS, mounts(ghast).with(slot, stack));
    }

    /**
     * Returns a ghast's shield state.
     *
     * @param ghast the ghast
     * @return whether its shields are raised, and its last block
     */
    public static ShieldGuard guard(HappyGhast ghast) {
        return ghast.getAttachedOrElse(GUARD, ShieldGuard.LOWERED);
    }

    /**
     * Returns what a ghast's shields can still take.
     *
     * @param ghast the ghast
     * @return the health they share
     */
    public static ShieldHealth health(HappyGhast ghast) {
        return ghast.getAttachedOrElse(HEALTH, ShieldHealth.FULL);
    }

    /**
     * Returns whether an item fits a shield slot.
     *
     * @param stack the item
     * @return true for shields
     */
    public static boolean isShield(ItemStack stack) {
        return stack.is(SHIELDS);
    }

    /**
     * Raises or lowers the shields for a rider's request. Only the front rider can, and only with a shield mounted.
     *
     * @param rider the player asking
     * @param raise whether to raise
     */
    public static void request(Player rider, boolean raise) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(rider);
        if (ghast != null && (!raise || (!ghast.isBaby() && mounts(ghast).any()))) {
            setRaised(ghast, raise ? rider : null);
        }
    }

    /**
     * Raises the shields for a pilot, or lowers them. Broken ones go up once they are whole again.
     *
     * @param ghast the ghast, on the server
     * @param pilot the player raising them, or null to lower
     */
    public static void setRaised(HappyGhast ghast, @Nullable Player pilot) {
        if (pilot != null) {
            RAISED_BY.put(ghast, pilot.getUUID());
        } else {
            RAISED_BY.remove(ghast);
        }
        long time = ghast.level().getGameTime();
        moveTo(ghast, pilot != null && !health(ghast).broken(time), time);
    }

    private static void moveTo(HappyGhast ghast, boolean raised, long time) {
        ShieldGuard guard = guard(ghast);
        ShieldGuard next = guard.withRaised(raised, time);
        if (next != guard) {
            ghast.setAttached(GUARD, next);
        }
    }

    /**
     * Drops any shield saved in front of the mouth by an earlier version, and lowers the shields when the pilot who
     * raised them is no longer the front rider or no shield is left. Raises broken ones again once they are whole.
     *
     * @param ghast the ghast, called every tick
     */
    public static void tick(HappyGhast ghast) {
        if (!(ghast.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack inMouth = mounts(ghast).get(ShieldSide.MOUTH_SLOT);
        if (!inMouth.isEmpty()) {
            ghast.spawnAtLocation(level, inMouth);
            setShield(ghast, ShieldSide.MOUTH_SLOT, ItemStack.EMPTY);
        }
        if (!guard(ghast).raised() && !RAISED_BY.containsKey(ghast)) {
            return;
        }
        Player pilot = GhastSeats.riderIn(ghast, SeatChoice.FRONT) instanceof Player player ? player : null;
        if (pilot == null || ShootFireballPayload.frontSeatMount(pilot) != ghast
                || !pilot.getUUID().equals(RAISED_BY.get(ghast)) || !mounts(ghast).any()) {
            setRaised(ghast, null);
        } else {
            setRaised(ghast, pilot);
        }
    }

    /**
     * Finds the raised shield that faces an attack. Whether it stops that kind of attack is for vanilla to decide.
     *
     * @param ghast the ghast being attacked
     * @param source the attack
     * @return the shield, or null if none can block now or covers that part of the ghast
     */
    public static @Nullable ShieldBlock facing(HappyGhast ghast, DamageSource source) {
        if (ghast.isBaby() || !guard(ghast).canBlock(ghast.level().getGameTime())) {
            return null;
        }
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return null;
        }
        Vec3 local = GhastFrame.toLocal(ghast, from);
        int slot;
        if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() instanceof Projectile projectile) {
            // The same answer as when it might have bounced off.
            slot = slotFor(ghast, projectile);
        } else if (ghast.getBoundingBox().contains(from)) {
            // Already past the shields.
            return null;
        } else {
            double half = ghast.getBbWidth() / 2.0;
            boolean beside = !GhastFlight.attitude(ghast).active()
                    && Math.max(Math.abs(from.x - ghast.getX()), Math.abs(from.z - ghast.getZ())) > half;
            slot = ShieldCoverage.slotFrom(local.x, local.z, local.y - GhastFrame.centreHeight(ghast), half,
                    GhastFrame.centreHeight(ghast), beside);
        }
        if (slot < 0 || mounts(ghast).get(slot).isEmpty()) {
            return null;
        }
        // Vanilla measures the attack's angle from where the defender looks, across the ground. Give it a look that comes
        // out at the angle from the shield's side in the ghast's own frame.
        ShieldSide side = ShieldSide.of(slot);
        boolean facesAlong = side == ShieldSide.FRONT || side == ShieldSide.BACK;
        double outward = Math.abs(facesAlong ? local.z : local.x);
        double across = Math.abs(facesAlong ? local.x : local.z);
        Vec3 toward = from.subtract(ghast.position());
        double yaw = Math.atan2(-toward.x, toward.z) + Math.atan2(across, outward);
        return new ShieldBlock(slot, mounts(ghast).get(slot), (float) Math.toDegrees(yaw));
    }

    /**
     * Shows and records that a shield stopped an attack, and wears the shield as a player's would. Vanilla only wears the
     * shields of players.
     *
     * @param level the ghast's level
     * @param ghast the ghast
     * @param block the shield
     * @param damage the damage it stopped
     */
    public static void onBlocked(ServerLevel level, HappyGhast ghast, ShieldBlock block, float damage) {
        recoil(level, ghast, block.slot(), shieldPosition(ghast, block.slot()));
        wear(level, ghast, block.slot(), damage);
    }

    /**
     * Takes shield health for an attack that would disable a player's shield, and breaks the shields when none is left.
     *
     * @param level the ghast's level
     * @param ghast the ghast
     * @param shield the shield it hit
     * @param seconds how long the attacker disables shields for
     */
    public static void strike(ServerLevel level, HappyGhast ghast, ItemStack shield, float seconds) {
        BlocksAttacks blocking = shield.get(DataComponents.BLOCKS_ATTACKS);
        // As BlocksAttacks counts them. Shields that can't be disabled take nothing.
        int ticks = blocking != null ? Math.round(seconds * blocking.disableCooldownScale() * 20.0F) : 0;
        if (blocking == null || ticks <= 0) {
            return;
        }
        long time = level.getGameTime();
        ShieldHealth health = health(ghast).struck(time, ticks);
        ghast.setAttached(HEALTH, health);
        if (health.broken(time)) {
            // Plays the shield's own sound for it.
            blocking.disable(level, ghast, seconds, shield);
            moveTo(ghast, false, time);
        }
    }

    // The middle of a raised shield.
    private static Vec3 shieldPosition(HappyGhast ghast, int slot) {
        double half = ghast.getBbWidth() / 2.0;
        double along = (1 - ShieldSide.position(slot)) * half * 2.0 / ShieldSide.PER_SIDE;
        double height = GhastFrame.centreHeight(ghast);
        return GhastFrame.toWorld(ghast, switch (ShieldSide.of(slot)) {
            case FRONT -> new Vec3(along, height, half);
            case BACK -> new Vec3(along, height, -half);
            case LEFT -> new Vec3(half, height, along);
            case RIGHT -> new Vec3(-half, height, along);
        });
    }

    /**
     * Decides whether a projectile bounces off a raised shield. On the server a deflection also plays the shield's
     * block sound, wears the shield, starts the cooldown and shows the recoil.
     *
     * @param ghast the ghast being hit
     * @param projectile the projectile
     * @return {@link ProjectileDeflection#REVERSE} if a shield deflects it, otherwise {@link ProjectileDeflection#NONE}
     */
    public static ProjectileDeflection deflection(HappyGhast ghast, Projectile projectile) {
        long time = ghast.level().getGameTime();
        ShieldGuard guard = guard(ghast);
        if (ghast.isBaby() || !guard.canBlock(time)) {
            return ProjectileDeflection.NONE;
        }
        int slot = slotFor(ghast, projectile);
        if (slot < 0 || mounts(ghast).get(slot).isEmpty()) {
            return ProjectileDeflection.NONE;
        }
        if (ghast.level() instanceof ServerLevel level) {
            bounce(level, ghast, projectile, slot);
        }
        return ProjectileDeflection.REVERSE;
    }

    /**
     * Returns the shield slot facing a projectile.
     *
     * @param ghast the ghast
     * @param projectile the projectile
     * @return the slot, or -1 for the top and bottom
     */
    public static int slotFor(HappyGhast ghast, Projectile projectile) {
        // The same frame that places the mouth, including the transformation turn and any tilt left from flying.
        Vec3 offset = GhastFrame.toLocal(ghast, projectile.position());
        Vec3 motion = GhastFrame.directionToLocal(ghast, projectile.getDeltaMovement());
        return ShieldCoverage.slotFor(offset.x, offset.z, motion.x, motion.z, motion.y, ghast.getBbWidth() / 2.0);
    }

    /**
     * Drops every mounted shield, as a horse drops its armour.
     *
     * @param ghast the dying ghast
     * @param level its level
     */
    public static void dropAll(HappyGhast ghast, ServerLevel level) {
        ShieldMounts mounts = mounts(ghast);
        for (int slot = 0; slot < ShieldSide.SLOTS; slot++) {
            if (!mounts.get(slot).isEmpty()) {
                ghast.spawnAtLocation(level, mounts.get(slot));
            }
        }
        ghast.setAttached(MOUNTS, ShieldMounts.EMPTY);
    }

    /**
     * Returns the impact damage a projectile would deal, which sets the shield's wear as it does for a player.
     * Explosions and status effects are not included.
     *
     * @param projectile the projectile
     * @return the damage, 0 for harmless projectiles such as snowballs
     */
    public static float impactDamage(Projectile projectile) {
        return switch (projectile) {
            case ChargedFireball fireball -> fireball.strength().impactDamage();
            case ThrownTrident ignored -> 8.0F;
            // Vanilla's arrow damage before enchantments: speed times base damage, rounded up.
            case AbstractArrow arrow -> Mth.ceil(Math.clamp(
                    arrow.getDeltaMovement().length() * ((AbstractArrowAccessor) arrow).superhappyghast$baseDamage(),
                    0.0, Integer.MAX_VALUE));
            case LargeFireball ignored -> 6.0F;
            case SmallFireball ignored -> 5.0F;
            case WitherSkull ignored -> 8.0F;
            case ShulkerBullet ignored -> 4.0F;
            case LlamaSpit ignored -> 1.0F;
            case AbstractWindCharge ignored -> 1.0F;
            default -> 0.0F;
        };
    }

    private static void bounce(ServerLevel level, HappyGhast ghast, Projectile projectile, int slot) {
        BlocksAttacks blocking = mounts(ghast).get(slot).get(DataComponents.BLOCKS_ATTACKS);
        if (blocking != null) {
            blocking.onBlocked(level, ghast);
        } else {
            level.playSound(null, ghast.getX(), ghast.getY(), ghast.getZ(), SoundEvents.SHIELD_BLOCK,
                    ghast.getSoundSource(), 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        }
        recoil(level, ghast, slot, projectile.position());
        wear(level, ghast, slot, impactDamage(projectile));
    }

    // Every block starts the shared cooldown, swings the shield and puts off the refill of the shields' health.
    private static void recoil(ServerLevel level, HappyGhast ghast, int slot, Vec3 at) {
        long time = level.getGameTime();
        ghast.setAttached(GUARD, guard(ghast).withBlock(time, slot));
        ghast.setAttached(HEALTH, health(ghast).hit(time));
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.3);
    }

    private static void wear(ServerLevel level, HappyGhast ghast, int slot, float damage) {
        ItemStack shield = mounts(ghast).get(slot).copy();
        BlocksAttacks blocking = shield.get(DataComponents.BLOCKS_ATTACKS);
        int wear = blocking != null ? blocking.itemDamage().apply(damage) : 0;
        if (wear > 0) {
            shield.hurtAndBreak(wear, level, null, broken -> {
                Holder<SoundEvent> sound = broken.get(DataComponents.BREAK_SOUND);
                if (sound != null) {
                    level.playSound(null, ghast.getX(), ghast.getY(), ghast.getZ(), sound, ghast.getSoundSource(),
                            0.8F, 0.8F + level.getRandom().nextFloat() * 0.4F);
                }
            });
            setShield(ghast, slot, shield.isEmpty() ? ItemStack.EMPTY : shield);
        }
    }
}
