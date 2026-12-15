package io.github.mcchicken811.superhappyghast.rocket;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Rocket boosts. A pilot who uses at least {@value #ROCKETS} firework rockets spends that many to push the ghast along
 * for a while. In hover mode the push follows the ghast's movement, flattened onto its left and right faces. In fly
 * mode it is always straight ahead.
 *
 * <p>The pilot's client starts the boost as soon as the key is pressed and adds the push, as it moves any ridden mount.
 * The server spends the rockets and syncs the boost to the other players. Neither waits for the other or compares
 * clocks, so a lagging server doesn't swallow or shorten a boost.
 */
public final class GhastRockets {
    /** Rockets a boost takes. */
    public static final int ROCKETS = 5;

    /** Speed the boost adds in fly mode, in blocks per tick. */
    public static final double FLY_SPEED = 1.2;

    /** Speed the boost pulls the ghast toward in hover mode, in blocks per tick. */
    public static final double HOVER_SPEED = 1.2;

    /**
     * Where the four rockets sit in the ghast's frame, at the top and bottom of its left and right faces: left, up and
     * forward from its feet.
     */
    public static final List<Vec3> MOUNTS = List.of(new Vec3(2.5, 3.4, 0.0), new Vec3(2.5, 0.6, 0.0),
            new Vec3(-2.5, 3.4, 0.0), new Vec3(-2.5, 0.6, 0.0));

    /** The current boost, synced to every client that sees the ghast. Not saved. */
    public static final AttachmentType<RocketBoost> BOOST = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "rocket_boost"),
            builder -> builder.syncWith(RocketBoost.STREAM_CODEC, AttachmentSyncPredicate.all()));

    // Movement along the side faces slower than this has no clear direction.
    private static final double MIN_MOVEMENT = 0.04;
    // Degrees the direction must change by before it is sent again.
    private static final float MIN_TURN = 2.0F;

    // Server ticks after a boost starts during which another request is a duplicate. The client refuses new boosts while
    // one burns, and a server catching up after lag can get its requests close together.
    private static final int DUPLICATE_TICKS = 3;

    // Set once on the client, where it stays null on a dedicated server.
    private static @Nullable PilotClient pilotClient;

    private GhastRockets() {}

    /** The boosts of the player on this client. */
    public interface PilotClient {
        /**
         * Returns whether the server supports boosts.
         *
         * @return true on a server with the mod
         */
        boolean supported();

        /**
         * Returns whether the piloted ghast's rockets burn, by this client's own count.
         *
         * @param ghast the ghast this player pilots
         * @return true during a boost
         */
        boolean burning(HappyGhast ghast);

        /**
         * Starts pushing and drawing a boost at once, without waiting for the server.
         *
         * @param ghast the ghast this player pilots
         * @param duration how many ticks it lasts
         */
        void start(HappyGhast ghast, int duration);
    }

    /**
     * Sets this client's side of boosting.
     *
     * @param client the client's boosts
     */
    public static void setPilotClient(PilotClient client) {
        pilotClient = client;
    }

    /** Registers the attachment and the pilot's use of rockets, wherever they point. */
    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> use(player, hand));
        // A pilot aiming at a block or a mob boosts too, instead of setting off a rocket there.
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> use(player, hand));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> use(player, hand));
    }

    /**
     * Returns a ghast's boost as the server knows it.
     *
     * @param ghast the ghast, on the server
     * @return the boost, or null when no rockets burn
     */
    public static @Nullable RocketBoost boost(HappyGhast ghast) {
        RocketBoost boost = ghast.getAttached(BOOST);
        return boost != null && boost.burning(ghast.level().getGameTime()) ? boost : null;
    }

    /**
     * Starts a boost if a pilot uses enough rockets. On the client it starts the push and the rockets, and on the server
     * it takes the rockets and tells the other players.
     *
     * @param player the player using an item
     * @param hand the hand holding it
     * @return {@link InteractionResult#SUCCESS} for a boost, {@link InteractionResult#FAIL} during one, so holding the
     *     use key doesn't waste rockets, or {@link InteractionResult#PASS} to leave the item to vanilla
     */
    public static InteractionResult use(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HappyGhast ghast = stack.is(Items.FIREWORK_ROCKET) ? GhastFlight.pilotedMount(player) : null;
        if (ghast == null) {
            return InteractionResult.PASS;
        }
        Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
        int duration = RocketBoost.durationFor(fireworks != null ? fireworks.flightDuration() : 1);
        if (ghast.level().isClientSide()) {
            PilotClient client = pilotClient;
            if (client == null || !client.supported()) {
                return InteractionResult.PASS;
            }
            if (client.burning(ghast)) {
                return InteractionResult.FAIL;
            }
            if (stack.getCount() < ROCKETS) {
                return InteractionResult.PASS;
            }
            client.start(ghast, duration);
            return InteractionResult.SUCCESS;
        }
        long now = ghast.level().getGameTime();
        RocketBoost last = ghast.getAttached(BOOST);
        if (last != null && now - last.startedAt() < DUPLICATE_TICKS) {
            return InteractionResult.FAIL;
        }
        if (stack.getCount() < ROCKETS) {
            return InteractionResult.PASS;
        }
        Float angle = movementAngle(ghast, ghast.getKnownMovement());
        ghast.setAttached(BOOST, new RocketBoost(now, duration, angle != null ? angle : 0.0F));
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        stack.consume(ROCKETS, player);
        ghast.level().playSound(null, ghast.getX(), ghast.getY(), ghast.getZ(),
                SoundEvents.FIREWORK_ROCKET_LAUNCH, ghast.getSoundSource(), 3.0F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    /**
     * Turns the rockets with the ghast's movement, and ends the boost when it has burned out or the pilot leaves.
     *
     * @param ghast the ghast, called every tick
     */
    public static void tick(HappyGhast ghast) {
        RocketBoost boost = ghast.level().isClientSide() ? null : ghast.getAttached(BOOST);
        if (boost == null) {
            return;
        }
        boolean piloted = false;
        for (Entity rider : ghast.getPassengers()) {
            piloted |= rider instanceof Player player && GhastFlight.pilotedMount(player) == ghast;
        }
        if (!piloted || !boost.burning(ghast.level().getGameTime())) {
            ghast.removeAttached(BOOST);
            return;
        }
        Float angle = movementAngle(ghast, ghast.getKnownMovement());
        if (angle != null && Math.abs(Mth.wrapDegrees(angle - boost.angle())) >= MIN_TURN) {
            ghast.setAttached(BOOST, boost.turned(angle));
        }
    }

    /**
     * Returns the direction a ghast's rockets should point.
     *
     * @param ghast the ghast
     * @param movement its movement in the world
     * @return the angle in degrees, or null when the movement gives no clear direction
     */
    public static @Nullable Float movementAngle(HappyGhast ghast, Vec3 movement) {
        if (GhastFlight.inFlyMode(ghast)) {
            return 0.0F;
        }
        // Leaving out the sideways part projects the movement onto the left and right faces.
        Vec3 local = GhastFrame.directionToLocal(ghast, movement);
        return Math.hypot(local.y, local.z) < MIN_MOVEMENT ? null : RocketBoost.angleOf(local.y, local.z);
    }
}
