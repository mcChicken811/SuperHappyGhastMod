package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Fixtures standing on a harnessed Happy Ghast's top, such as chests.
 *
 * <p>Sneak-using an accepted item on a harnessed adult ghast places it on the {@link DeckSpot} nearest the aimed
 * point, facing the player. Sneak-using an empty hand on a fixture takes it back and drops its storage. Right-clicking
 * a fixture without sneaking uses it, for example opening a chest. A fixture on a seat's spot blocks that seat, and a
 * rider blocks the spot under them.
 *
 * <p>The interaction runs on both sides: the client predicts the result from the synced deck so the click swings and
 * reaches the server, and only the server changes anything.
 */
public final class GhastDeck {
    /** What stands on each spot, saved and synced to every client that sees the ghast. */
    public static final AttachmentType<Deck> DECK = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck"),
            builder -> builder.initializer(() -> Deck.EMPTY)
                    .persistent(Deck.CODEC)
                    .syncWith(Deck.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Each fixture's stored items, saved but never synced. */
    public static final AttachmentType<DeckStorage> STORAGE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_storage"),
            builder -> builder.initializer(() -> DeckStorage.EMPTY).persistent(DeckStorage.CODEC));

    /** Half a fixture's width: a full block, like a placed chest's outline. */
    public static final double HALF_WIDTH = 0.5;

    /** A fixture's height, a chest's 14 pixels. */
    public static final double HEIGHT = 0.875;

    private GhastDeck() {}

    /** Registers the attachments and the deck interaction. */
    public static void register() {
        DeckFixtureTypes.bootstrap();
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof HappyGhast ghast && hit != null ? interact(player, hand, ghast, hit.getLocation())
                        : InteractionResult.PASS);
    }

    /**
     * Returns what stands on a ghast's deck.
     *
     * @param ghast the ghast
     * @return its deck
     */
    public static Deck deck(HappyGhast ghast) {
        return ghast.getAttachedOrElse(DECK, Deck.EMPTY);
    }

    /**
     * Returns a ghast's stored fixture items.
     *
     * @param ghast the ghast
     * @return its storage
     */
    public static DeckStorage storage(HappyGhast ghast) {
        return ghast.getAttachedOrElse(STORAGE, DeckStorage.EMPTY);
    }

    /**
     * Returns whether a fixture stands on a seat's spot, which keeps riders off it.
     *
     * @param ghast the ghast
     * @param seat a seat
     * @return true if the seat's spot holds a fixture
     */
    public static boolean blocksSeat(HappyGhast ghast, int seat) {
        DeckSpot spot = DeckSpot.onSeat(seat);
        return spot != null && deck(ghast).get(spot) != null;
    }

    /**
     * Handles a player using an item or empty hand on a ghast.
     *
     * @param player the player
     * @param hand the hand used
     * @param ghast the ghast
     * @param aimed the world point the player clicked, on the ghast or on a fixture
     * @return {@link InteractionResult#SUCCESS} if the deck handled it, {@link InteractionResult#FAIL} if it refused,
     *     or {@link InteractionResult#PASS} to leave the click to other handlers, such as boarding
     */
    public static InteractionResult interact(Player player, InteractionHand hand, HappyGhast ghast, Vec3 aimed) {
        if (ghast.isBaby() || ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty()) {
            return InteractionResult.PASS;
        }
        Vec3 local = GhastFrame.toLocal(ghast, aimed);
        DeckSpot clicked = fixtureAt(ghast, local);
        ItemStack held = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            DeckFixtureType type = DeckFixtureTypes.forItem(held);
            DeckSpot spot = clicked != null ? clicked : DeckSpot.nearest(local.x, local.z);
            if (type != null) {
                return place(player, hand, ghast, spot, type, local);
            }
            if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && spot != null && deck(ghast).get(spot) != null) {
                return remove(player, ghast, spot);
            }
            return InteractionResult.PASS;
        }
        DeckFixture fixture = clicked != null ? deck(ghast).get(clicked) : null;
        if (clicked == null || fixture == null || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            fixture.type().use(serverPlayer, ghast, clicked, fixture);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Returns whether a fixture could go on a spot now.
     *
     * @param ghast the ghast
     * @param spot the spot
     * @return true if the spot is free and nobody sits on it
     */
    public static boolean canPlace(HappyGhast ghast, DeckSpot spot) {
        return deck(ghast).get(spot) == null
                && (spot.seat() < 0 || GhastSeats.riderIn(ghast, spot.seat()) == null);
    }

    private static InteractionResult place(Player player, InteractionHand hand, HappyGhast ghast,
            @Nullable DeckSpot spot, DeckFixtureType type, Vec3 aimedLocal) {
        // Aiming at the pilot's seat at the front middle places nothing.
        if (spot == null || !canPlace(ghast, spot)) {
            return InteractionResult.FAIL;
        }
        if (ghast.level() instanceof ServerLevel level) {
            ItemStack held = player.getItemInHand(hand);
            DeckFixture fixture = new DeckFixture(type, held.copyWithCount(1), facingToward(ghast, spot, player));
            ghast.setAttached(DECK, deck(ghast).with(spot, fixture));
            held.consume(1, player);
            BlockSoundSet sounds = type.sounds(fixture.item(), level);
            sounds.placeSound().ifPresent(sound -> playAt(level, ghast, spot, sound, sounds));
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult remove(Player player, HappyGhast ghast, DeckSpot spot) {
        if (ghast.level() instanceof ServerLevel level) {
            DeckFixture fixture = deck(ghast).get(spot);
            if (fixture != null) {
                dropStorage(ghast, level, spot, fixture);
                ghast.setAttached(DECK, deck(ghast).with(spot, null));
                ItemStack returned = fixture.item().copy();
                if (!player.getInventory().add(returned)) {
                    player.spawnAtLocation(level, returned);
                }
                BlockSoundSet sounds = fixture.type().sounds(fixture.item(), level);
                sounds.breakSound().ifPresent(sound -> playAt(level, ghast, spot, sound, sounds));
            }
        }
        return InteractionResult.SUCCESS;
    }

    // As vanilla plays a placed block's sounds: halfway to full volume, slightly low.
    private static void playAt(ServerLevel level, HappyGhast ghast, DeckSpot spot, Holder<SoundEvent> sound,
            BlockSoundSet sounds) {
        Vec3 at = spotPosition(ghast, spot);
        level.playSound(null, at.x, at.y, at.z, sound, ghast.getSoundSource(), (sounds.volume() + 1.0F) / 2.0F,
                sounds.pitch() * 0.8F);
    }

    /**
     * Drops every fixture and its storage, as a dying horse drops its chest.
     *
     * @param ghast the dying ghast
     * @param level its level
     */
    public static void dropAll(HappyGhast ghast, ServerLevel level) {
        for (Map.Entry<DeckSpot, DeckFixture> entry : deck(ghast).fixtures().entrySet()) {
            dropStorage(ghast, level, entry.getKey(), entry.getValue());
            ghast.spawnAtLocation(level, entry.getValue().item().copy());
        }
        ghast.setAttached(DECK, Deck.EMPTY);
    }

    private static void dropStorage(HappyGhast ghast, ServerLevel level, DeckSpot spot, DeckFixture fixture) {
        List<ItemStack> items = storage(ghast).get(spot, fixture.type().storageSize());
        Vec3 at = spotPosition(ghast, spot);
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, at.x, at.y, at.z, stack);
            }
        }
        ghast.setAttached(STORAGE, storage(ghast).with(spot, List.of()));
    }

    /**
     * Returns the world position of a spot's centre, on top of the ghast.
     *
     * @param ghast the ghast
     * @param spot the spot
     * @return the centre of a fixture standing there
     */
    public static Vec3 spotPosition(HappyGhast ghast, DeckSpot spot) {
        return GhastFrame.toWorld(ghast, new Vec3(spot.left(), DeckSpot.TOP + HEIGHT / 2.0, spot.forward()));
    }

    /**
     * Returns a fixture's box in the ghast's frame.
     *
     * @param spot the fixture's spot
     * @return the box, from the top up by {@link #HEIGHT}
     */
    public static AABB localBox(DeckSpot spot) {
        return new AABB(spot.left() - HALF_WIDTH, DeckSpot.TOP, spot.forward() - HALF_WIDTH,
                spot.left() + HALF_WIDTH, DeckSpot.TOP + HEIGHT, spot.forward() + HALF_WIDTH);
    }

    /**
     * Returns the nearest fixture a ray passes through, for aiming at fixtures above the ghast's hitbox.
     *
     * @param ghast the ghast
     * @param from the ray's start in the world
     * @param to the ray's end in the world
     * @return where the ray first meets a fixture, in the world, or null if it misses every fixture
     */
    public static @Nullable Vec3 clipFixtures(HappyGhast ghast, Vec3 from, Vec3 to) {
        Vec3 localFrom = GhastFrame.toLocal(ghast, from);
        Vec3 localTo = GhastFrame.toLocal(ghast, to);
        Vec3 best = null;
        for (DeckSpot spot : deck(ghast).fixtures().keySet()) {
            Vec3 hit = localBox(spot).clip(localFrom, localTo).orElse(null);
            if (hit != null && (best == null || hit.distanceToSqr(localFrom) < best.distanceToSqr(localFrom))) {
                best = hit;
            }
        }
        return best == null ? null : GhastFrame.toWorld(ghast, best);
    }

    private static @Nullable DeckSpot fixtureAt(HappyGhast ghast, Vec3 local) {
        for (DeckSpot spot : deck(ghast).fixtures().keySet()) {
            if (localBox(spot).inflate(0.01).contains(local)) {
                return spot;
            }
        }
        return null;
    }

    // Faces the fixture's front toward the player, in quarter turns of the ghast's frame.
    private static int facingToward(HappyGhast ghast, DeckSpot spot, Player player) {
        Vec3 local = GhastFrame.toLocal(ghast, player.position());
        double toLeft = local.x - spot.left();
        double toForward = local.z - spot.forward();
        if (Math.abs(toForward) >= Math.abs(toLeft)) {
            return toForward >= 0.0 ? 0 : 2;
        }
        return toLeft >= 0.0 ? 1 : 3;
    }
}
