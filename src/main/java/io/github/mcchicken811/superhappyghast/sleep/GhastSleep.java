package io.github.mcchicken811.superhappyghast.sleep;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;

/**
 * Sleeping Happy Ghasts.
 *
 * <p>Each of its form's sleep food that a ghast eats while nobody sits in its front seat adds {@link #TICKS_PER_FEED}
 * to its sleep: snowballs for a normal ghast, bones for a bone ghast and end stone for a dragon ghast
 * ({@link GhastForm#sleepFood()}). While any is left, it sleeps: it holds still, as vanilla holds a ghast still for a
 * player standing on it, and clients show a snoring face and a trail of "Z"s. Whoever takes the front seat wakes it,
 * and its sleep starts again from nothing.
 *
 * <p>The server counts the sleep and saves it with the ghast. Clients only learn whether it sleeps.
 */
public final class GhastSleep {
    /** How long one feed of sleep food makes a ghast sleep: a minute. */
    public static final int TICKS_PER_FEED = 20 * 60;

    /** The "Z" a sleeping ghast snores out. Clients make it themselves, in time with the snoring face. */
    public static final SimpleParticleType SNORE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "snore"), FabricParticleTypes.simple());

    /** Ticks of sleep left, saved with the ghast. It stays on the server. */
    static final AttachmentType<Integer> TICKS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "sleep_ticks"),
            builder -> builder.initializer(() -> 0).persistent(Codec.intRange(0, Integer.MAX_VALUE)));

    /** Whether the ghast sleeps, sent to every client that sees it. The server works it out from {@link #TICKS}. */
    static final AttachmentType<Boolean> ASLEEP = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "asleep"),
            builder -> builder.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    private GhastSleep() {}

    /** Loads this class so its attachments and particle register during mod initialization. */
    public static void register() {}

    /**
     * Returns whether a ghast sleeps.
     *
     * @param ghast the ghast
     * @return true while it has sleep left, as the server counts it or a client was told
     */
    public static boolean isAsleep(HappyGhast ghast) {
        return ghast.level().isClientSide() ? ghast.getAttachedOrElse(ASLEEP, false) : ticksLeft(ghast) > 0;
    }

    /**
     * Returns how much sleep a ghast has left. Only the server knows.
     *
     * @param ghast the ghast
     * @return ticks, or 0 when it is awake
     */
    public static int ticksLeft(HappyGhast ghast) {
        return ghast.getAttachedOrElse(TICKS, 0);
    }

    /**
     * Returns whether an item makes a ghast sleep when it eats it.
     *
     * @param ghast the ghast
     * @param stack the item
     * @return true for its form's sleep food
     */
    public static boolean makesSleep(HappyGhast ghast, ItemStack stack) {
        return stack.is(GhastAttachments.form(ghast).form().sleepFood());
    }

    /**
     * Returns whether a ghast can sleep now: only without a pilot.
     *
     * @param ghast the ghast
     * @return true while nobody sits in its front seat
     */
    public static boolean canSleep(HappyGhast ghast) {
        return !ghast.isBaby() && ghast.isAlive() && GhastSeats.riderIn(ghast, SeatChoice.FRONT) == null;
    }

    /**
     * Adds one feed's sleep, on the server, if the ghast can sleep.
     *
     * @param ghast the ghast that ate it
     * @return true if it now sleeps longer
     */
    public static boolean fed(HappyGhast ghast) {
        if (ghast.level().isClientSide() || !canSleep(ghast)) {
            return false;
        }
        set(ghast, (int) Math.min(Integer.MAX_VALUE, (long) ticksLeft(ghast) + TICKS_PER_FEED));
        return true;
    }

    /**
     * Wakes a ghast whose front seat someone took, and starts its sleep again from nothing.
     *
     * @param ghast the ghast
     * @return true if it was asleep
     */
    public static boolean wakeIfPiloted(HappyGhast ghast) {
        if (ghast.level().isClientSide() || ticksLeft(ghast) == 0 || canSleep(ghast)) {
            return false;
        }
        set(ghast, 0);
        return true;
    }

    /**
     * Counts down a ghast's sleep. Called every tick, on both sides.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        if (ghast.level().isClientSide()) {
            return;
        }
        int left = ticksLeft(ghast);
        if (left > 0) {
            set(ghast, canSleep(ghast) ? left - 1 : 0);
        } else if (ghast.getAttachedOrElse(ASLEEP, false)) {
            ghast.setAttached(ASLEEP, false);
        }
    }

    private static void set(HappyGhast ghast, int ticks) {
        if (ticks > 0) {
            ghast.setAttached(TICKS, ticks);
        } else {
            ghast.removeAttached(TICKS);
        }
        // Clients only hear when it falls asleep or wakes.
        if (ghast.getAttachedOrElse(ASLEEP, false) != ticks > 0) {
            ghast.setAttached(ASLEEP, ticks > 0);
        }
    }
}
