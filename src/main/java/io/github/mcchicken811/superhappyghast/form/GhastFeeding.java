package io.github.mcchicken811.superhappyghast.form;

import io.github.mcchicken811.superhappyghast.HappyGhastMouth;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Feeding Happy Ghasts and running their transformations.
 *
 * <p>A player feeds a ghast by using a food item while riding it, or by using the item on its mouth from outside.
 * Eating {@value GhastFormState#FEEDS_TO_TRANSFORM} of one form's food in a row turns the ghast into that form.
 * Foods in {@link #FOOD} that lead to no form, such as snowballs, heal a little and break the streak. Each form's sleep
 * food also makes a ghast without a pilot sleep for a while ({@link GhastSleep}), and other forms' sleep food is
 * refused.
 */
public final class GhastFeeding {
    /** Items a Happy Ghast eats and follows its favourite rider for. */
    public static final TagKey<Item> FOOD =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast_food"));

    /** How close to the mouth centre, in blocks, a click must land to feed a ghast from outside. */
    public static final double MOUTH_REACH = 1.0;

    /** Health restored by food that leads to no form. */
    static final float TREAT_HEALING = 1.0F;

    private GhastFeeding() {}

    /** Hooks feeding into item, block and entity use. Each hook runs on both sides. */
    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> feedMount(player, hand));
        // Riders feed instead of placing food blocks such as bone blocks.
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> feedMount(player, hand));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            InteractionResult mounted = feedMount(player, hand);
            if (mounted != InteractionResult.PASS || !(entity instanceof HappyGhast ghast)) {
                return mounted;
            }
            return isAtMouth(ghast, hit.getLocation()) ? tryFeed(player, ghast, hand) : InteractionResult.PASS;
        });
    }

    /**
     * Checks whether an item is Happy Ghast food.
     *
     * @param stack the item
     * @return true for items in {@link #FOOD}
     */
    public static boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    /**
     * Checks whether a point lies on a ghast's mouth.
     *
     * @param ghast the ghast
     * @param point a world position, such as where a click hit the ghast
     * @return true within {@link #MOUTH_REACH} of the mouth centre
     */
    public static boolean isAtMouth(HappyGhast ghast, Vec3 point) {
        return point.distanceTo(HappyGhastMouth.worldPosition(ghast)) <= MOUTH_REACH;
    }

    /**
     * Checks whether a ghast would eat an item now.
     *
     * @param ghast the ghast
     * @param stack the offered item
     * @return true for food that an adult, living, non-transforming ghast does not already match, and that isn't
     *     another form's sleep food
     */
    public static boolean canFeed(HappyGhast ghast, ItemStack stack) {
        if (!isFood(stack) || ghast.isBaby() || !ghast.isAlive()) {
            return false;
        }
        GhastForm target = GhastForm.transformedBy(stack);
        GhastFormState state = GhastAttachments.form(ghast);
        if (target != null) {
            return state.accepts(target);
        }
        GhastForm sleeper = GhastForm.sleptBy(stack);
        return !state.transforming() && (sleeper == null || sleeper == state.form());
    }

    private static InteractionResult feedMount(Player player, InteractionHand hand) {
        if (player.isSpectator() || !(player.getVehicle() instanceof HappyGhast ghast)) {
            return InteractionResult.PASS;
        }
        return tryFeed(player, ghast, hand);
    }

    /**
     * Feeds the player's held item to a ghast if it will eat it.
     *
     * @param player the feeding player
     * @param ghast the ghast
     * @param hand the hand holding the food
     * @return success when the ghast eats, so the client sends the action and skips the item's own use
     */
    public static InteractionResult tryFeed(Player player, HappyGhast ghast, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || !canFeed(ghast, stack)) {
            return InteractionResult.PASS;
        }
        if (ghast.level() instanceof ServerLevel level) {
            feed(level, ghast, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private static void feed(ServerLevel level, HappyGhast ghast, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GhastForm target = GhastForm.transformedBy(stack);
        GhastFormState before = GhastAttachments.form(ghast);
        GhastFormState after;
        ParticleOptions particle;
        if (target == null) {
            ghast.heal(TREAT_HEALING);
            if (GhastSleep.makesSleep(ghast, stack)) {
                GhastSleep.fed(ghast);
            }
            after = before.streakBroken();
            particle = ParticleTypes.HAPPY_VILLAGER;
        } else {
            after = before.fed(target, level.getGameTime());
            particle = target.feedParticle();
        }
        ghast.setAttached(GhastAttachments.FORM, after);
        consume(player, hand, stack);

        // Stronger effects as the streak nears a transformation.
        float progress = after.transforming() ? 1.0F : after.streakProgress();
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        double spread = 0.2 + progress;
        level.sendParticles(particle, mouth.x, mouth.y, mouth.z, 3 + Math.round(progress * 45.0F),
                spread, spread, spread, 0.02 + progress * 0.12);
        level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL,
                1.0F, 0.8F + progress * 0.6F);
        if (after.transforming()) {
            level.playSound(null, ghast.getX(), ghast.getY(), ghast.getZ(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.NEUTRAL, 2.0F, 1.0F);
        }
    }

    private static void consume(Player player, InteractionHand hand, ItemStack stack) {
        ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
        if (remainder != null) {
            // Dragon's breath leaves its glass bottle, as drinking would.
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, remainder.create()));
        } else {
            stack.consume(1, player);
        }
    }

    /**
     * Advances a ghast's ride history and transformation. Called every server tick.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        if (!(ghast.level() instanceof ServerLevel level)) {
            return;
        }
        long time = level.getGameTime();
        if (ghast.isVehicle()) {
            RideHistory history = ghast.getAttachedOrCreate(GhastAttachments.RIDE_HISTORY);
            for (Entity passenger : ghast.getPassengers()) {
                if (passenger instanceof Player player) {
                    history.record(player.getUUID(), time);
                }
            }
        }
        GhastFormState state = GhastAttachments.form(ghast);
        if (state.transforming()) {
            transformationEffects(level, ghast, state, time);
            GhastFormState next = state.advancedTo(time);
            if (next != state) {
                ghast.setAttached(GhastAttachments.FORM, next);
            }
        }
    }

    private static void transformationEffects(ServerLevel level, HappyGhast ghast, GhastFormState state, long time) {
        long elapsed = time - state.transformStart();
        float t = state.transformProgress(time, 0.0F);
        Vec3 centre = ghast.getBoundingBox().getCenter();
        RandomSource random = ghast.getRandom();
        double radius = ghast.getBbWidth() * 0.5;
        // Particles in the new form's colour shoot outward, more of them as the turn speeds up.
        int bursts = 4 + Math.round(8.0F * (float) Math.sin(Math.PI * t));
        for (int i = 0; i < bursts; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian())
                    .normalize();
            Vec3 start = centre.add(direction.scale(radius));
            level.sendParticles(state.transformTo().feedParticle(), start.x, start.y, start.z, 0,
                    direction.x, direction.y, direction.z, 0.35);
        }
        // Smoke thickens toward the middle, hiding the body while the texture changes halfway through.
        float density = (float) Math.sin(Math.PI * Math.clamp((t - 0.25F) / 0.6F, 0.0F, 1.0F));
        if (density > 0.0F) {
            double spread = radius * 0.8;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, centre.x, centre.y, centre.z,
                    Math.round(12 * density), spread, spread, spread, 0.01);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, centre.x, centre.y, centre.z,
                    Math.round(40 * density), spread, spread, spread, 0.02);
            level.sendParticles(ParticleTypes.CLOUD, centre.x, centre.y, centre.z,
                    Math.round(25 * density), spread, spread, spread, 0.02);
        }
        if (elapsed == GhastFormState.TRANSFORM_TICKS / 2) {
            level.sendParticles(ParticleTypes.EXPLOSION, centre.x, centre.y, centre.z, 14, radius * 0.6,
                    radius * 0.6, radius * 0.6, 0.0);
            level.sendParticles(ParticleTypes.POOF, centre.x, centre.y, centre.z, 80, radius, radius, radius, 0.1);
            level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL,
                    2.0F, 0.8F);
        }
    }

    /**
     * Returns the extra body yaw of a ghast's transformation turn. Rendering and the mouth position both use it.
     *
     * @param ghast the ghast
     * @param partialTick the fraction of the current tick
     * @return degrees from 0 to 360, or 0 when not transforming
     */
    public static float spinDegrees(HappyGhast ghast, float partialTick) {
        return GhastAttachments.form(ghast).spinDegrees(ghast.level().getGameTime(), partialTick);
    }

    /**
     * Returns the player the ghast should follow: the food holder in range who rode it longest recently,
     * or the nearest if no one has ridden it.
     *
     * @param ghast the ghast
     * @param range the search radius, in blocks
     * @return the player to follow, or null when no nearby player holds food
     */
    public static @Nullable Player favouriteFoodHolder(HappyGhast ghast, double range) {
        return favouriteFoodHolder(ghast, range, ghast.level().players());
    }

    /**
     * Chooses the player the ghast should follow from the given candidates.
     *
     * @param ghast the ghast
     * @param range the search radius, in blocks
     * @param candidates the players to consider, normally everyone in the level
     * @return the food holder in range who rode the ghast longest recently, nearest first on a tie, or null
     */
    public static @Nullable Player favouriteFoodHolder(HappyGhast ghast, double range,
            Iterable<? extends Player> candidates) {
        long time = ghast.level().getGameTime();
        @Nullable RideHistory history = ghast.getAttached(GhastAttachments.RIDE_HISTORY);
        @Nullable Player best = null;
        int bestTicks = -1;
        double bestDistance = Double.MAX_VALUE;
        for (Player player : candidates) {
            double distance = player.distanceToSqr(ghast);
            if (player.isSpectator() || !player.isAlive() || distance > range * range || ghast.hasPassenger(player)
                    || !(isFood(player.getMainHandItem()) || isFood(player.getOffhandItem()))) {
                continue;
            }
            int ticks = history == null ? 0 : history.recentTicks(player.getUUID(), time);
            if (ticks > bestTicks || (ticks == bestTicks && distance < bestDistance)) {
                best = player;
                bestTicks = ticks;
                bestDistance = distance;
            }
        }
        return best;
    }
}
