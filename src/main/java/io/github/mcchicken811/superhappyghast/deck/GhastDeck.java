package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.mixin.BlockItemAccessor;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Working blocks on a harnessed Happy Ghast's top, such as chests, furnaces and crafting tables.
 *
 * <p>Sneak-using a block item on a harnessed adult ghast places it on the {@link DeckSpot} nearest the aimed point,
 * facing the player, if {@link DeckRules} allows it. Small decorations can also go in the gaps between blocks. Sneak-using an empty hand on a deck block takes it back and drops
 * its contents. Everything else a player does to a deck block, such as opening, using an item on it or breaking it, is
 * vanilla's own code running on the block's {@link DeckCell}. A block on a seat's spot blocks that seat, and a rider
 * blocks the spot under them.
 */
public final class GhastDeck {
    /** What stands on each spot, saved and synced to every client that sees the ghast. */
    public static final AttachmentType<Deck> DECK = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck"),
            builder -> builder.initializer(() -> Deck.EMPTY)
                    .persistent(Deck.CODEC)
                    .syncWith(Deck.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** What the deck's block entities hold, saved but never synced. */
    static final AttachmentType<DeckData> DATA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_data"),
            builder -> builder.initializer(DeckData::new).persistent(DeckData.CODEC));

    /** Chest contents from before the deck carried working blocks, only read. */
    static final AttachmentType<DeckStorage> STORAGE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_storage"),
            builder -> builder.initializer(() -> DeckStorage.EMPTY).persistent(DeckStorage.CODEC));

    private GhastDeck() {}

    /** Registers the attachments and the deck interactions. */
    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof HappyGhast ghast && hit != null ? place(player, hand, ghast, hit.getLocation())
                        : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> use(player, level, hand, hit.getBlockPos()));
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
     * Returns whether a block stands on a seat's spot, which keeps riders off it.
     *
     * @param ghast the ghast
     * @param seat a seat
     * @return true if the seat's spot holds a block
     */
    public static boolean blocksSeat(HappyGhast ghast, int seat) {
        DeckSpot spot = DeckSpot.onSeat(seat);
        return spot != null && deck(ghast).get(spot) != null;
    }

    /**
     * Runs the deck's blocks for a tick, on either side.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        if (ghast.isAlive()) {
            DeckBlocks.of(ghast).tick();
        }
    }

    /**
     * Places a block when a sneaking player uses its item on a ghast. Both sides run this: the client predicts it, so
     * the click swings, sounds and reaches the server.
     *
     * @param player the player
     * @param hand the hand used
     * @param ghast the ghast
     * @param aimed the world point the player clicked on the ghast
     * @return {@link InteractionResult#SUCCESS} if it was placed, {@link InteractionResult#FAIL} if it was refused, or
     *     {@link InteractionResult#PASS} to leave the click to other handlers, such as boarding
     */
    public static InteractionResult place(Player player, InteractionHand hand, HappyGhast ghast, Vec3 aimed) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof BlockItem item) || !takesBlocks(ghast, player)) {
            return InteractionResult.PASS;
        }
        BlockState state = item.getBlock().defaultBlockState();
        DeckSpot spot = aimedSpot(player, ghast, aimed, state);
        if (spot == null) {
            return InteractionResult.FAIL;
        }
        if (!DeckRules.fits(spot, state)) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable(DeckRules.isTooHeavy(state)
                        ? "deck.superhappyghast.too_heavy" : "deck.superhappyghast.does_not_fit", held.getHoverName()));
            }
            return InteractionResult.FAIL;
        }
        return item.place(context(player, hand, ghast, spot, state));
    }

    /**
     * Returns what {@link #place} would place, without placing it.
     *
     * @param player the player
     * @param hand the hand that would be used
     * @param ghast the ghast
     * @param aimed the world point the player aims at on the ghast
     * @return the block and its spot, or null if the click would place nothing
     */
    public static @Nullable DeckPreview preview(Player player, InteractionHand hand, HappyGhast ghast, Vec3 aimed) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof BlockItem item) || !takesBlocks(ghast, player)
                || !item.getBlock().isEnabled(player.level().enabledFeatures())
                || GhastFeeding.isAtMouth(ghast, aimed) && GhastFeeding.canFeed(ghast, held)) {
            return null;
        }
        BlockState state = item.getBlock().defaultBlockState();
        DeckSpot spot = aimedSpot(player, ghast, aimed, state);
        if (spot == null || !DeckRules.fits(spot, state)) {
            return null;
        }
        // The steps of BlockItem.place, up to changing the level.
        BlockPlaceContext context = context(player, hand, ghast, spot, state);
        BlockPlaceContext updated = context.canPlace() ? item.updatePlacementContext(context) : null;
        BlockState placed = updated != null ? ((BlockItemAccessor) item).superhappyghast$placementState(updated) : null;
        return placed != null && DeckRules.fits(spot, placed) ? new DeckPreview(new DeckCell(ghast, spot), placed)
                : null;
    }

    private static boolean takesBlocks(HappyGhast ghast, Player player) {
        return player.isSecondaryUseActive() && !player.isSpectator() && !ghast.isBaby()
                && !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty();
    }

    // The free spot the player aims at, or null. Aiming at the pilot's seat at the front middle finds none.
    private static @Nullable DeckSpot aimedSpot(Player player, HappyGhast ghast, Vec3 aimed, BlockState state) {
        Vec3 local = GhastFrame.toLocal(ghast, aimed);
        DeckSpot spot = DeckSpot.nearest(local.x, local.z, DeckRules.isDecoration(state));
        return spot != null && canPlace(ghast, spot) && player.mayBuild() ? spot : null;
    }

    private static DeckPlaceContext context(Player player, InteractionHand hand, HappyGhast ghast, DeckSpot spot,
            BlockState state) {
        return new DeckPlaceContext(player, hand, player.getItemInHand(hand), new DeckCell(ghast, spot),
                state.hasProperty(BlockStateProperties.ATTACH_FACE));
    }

    /**
     * Returns whether a block could go on a spot now.
     *
     * @param ghast the ghast
     * @param spot the spot
     * @return true if the spot is free and nobody sits on it
     */
    public static boolean canPlace(HappyGhast ghast, DeckSpot spot) {
        return deck(ghast).get(spot) == null
                && (spot.seat() < 0 || GhastSeats.riderIn(ghast, spot.seat()) == null);
    }

    // Takes a block back for a sneaking player's empty hand, and keeps blocks that are only for show from being used.
    private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockPos pos) {
        DeckCell cell = DeckCell.at(level, pos);
        DeckBlock block = cell != null ? cell.block() : null;
        if (block == null || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (hand == InteractionHand.MAIN_HAND && player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()
                && player.mayBuild()) {
            takeBack(player, block);
            return InteractionResult.SUCCESS;
        }
        return block.state().is(DeckRules.INERT) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Gives a deck block back to a player and drops its contents.
     *
     * @param player the player
     * @param block the block. Nothing happens on the client.
     */
    public static void takeBack(Player player, DeckBlock block) {
        if (!(block.ghast().level() instanceof ServerLevel level)) {
            return;
        }
        BlockSoundSet sounds = block.state().getSounds(level);
        Vec3 at = block.cell().centre();
        for (ItemStack stack : remove(block, level, player)) {
            if (!player.getInventory().add(stack)) {
                player.spawnAtLocation(level, stack);
            }
        }
        // As vanilla plays a placed block's sounds: halfway to full volume, slightly low.
        sounds.breakSound().ifPresent(sound -> level.playSound(null, at.x, at.y, at.z, sound,
                block.ghast().getSoundSource(), (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
    }

    // Removes a block, drops its contents and returns the block itself.
    private static List<ItemStack> remove(DeckBlock block, ServerLevel level, @Nullable Player player) {
        List<ItemStack> items = itemsOf(block, level, player);
        level.setBlock(block.anchor(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return items;
    }

    // What a Silk Touch pickaxe would get, which keeps a shulker box's contents or a pile's count. Blocks that don't
    // drop themselves even then, such as spawners, still come back, except what is left of a cake.
    private static List<ItemStack> itemsOf(DeckBlock block, ServerLevel level, @Nullable Player player) {
        BlockState state = block.state();
        ItemStack silkTouch = new ItemStack(Items.NETHERITE_PICKAXE);
        silkTouch.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = Block.getDrops(state, level, block.anchor(), block.entity(), player, silkTouch)
                .stream().filter(stack -> !stack.isEmpty()).toList();
        Item own = state.getBlock().asItem();
        boolean eaten = state.getValueOrElse(BlockStateProperties.BITES, 0) > 0;
        if (own == Items.AIR || eaten || drops.stream().anyMatch(stack -> stack.is(own))) {
            return drops;
        }
        return List.of(block.item().is(own) ? block.item().copyWithCount(1) : new ItemStack(own));
    }

    /**
     * Drops every block and its contents, as a dying horse drops its chest.
     *
     * @param ghast the dying ghast
     * @param level its level
     */
    public static void dropAll(HappyGhast ghast, ServerLevel level) {
        for (DeckBlock block : List.copyOf(DeckBlocks.of(ghast).all())) {
            for (ItemStack stack : remove(block, level, null)) {
                ghast.spawnAtLocation(level, stack);
            }
        }
    }

    // Puts the contents of a chest saved by an earlier version into its block entity.
    static void moveOldStorage(DeckCell cell, Container container) {
        DeckStorage storage = cell.ghast().getAttached(STORAGE);
        if (storage == null || !storage.slots().containsKey(cell.spot())) {
            return;
        }
        List<ItemStack> items = storage.get(cell.spot(), container.getContainerSize());
        for (int slot = 0; slot < items.size(); slot++) {
            container.setItem(slot, items.get(slot).copy());
        }
        cell.ghast().setAttached(STORAGE, storage.with(cell.spot(), List.of()));
    }

    /**
     * Returns the world position of a spot's centre, on top of the ghast.
     *
     * @param ghast the ghast
     * @param spot the spot
     * @return the centre of a full block standing there
     */
    public static Vec3 spotPosition(HappyGhast ghast, DeckSpot spot) {
        return new DeckCell(ghast, spot).centre();
    }

    /**
     * Returns the nearest deck block a ray passes through, as block code sees it.
     *
     * @param ghast the ghast
     * @param from the ray's start in the world
     * @param to the ray's end in the world
     * @param position the ghast's position, as drawn
     * @param rotation the ghast's rotation, as drawn
     * @return a hit on the block's anchor, or null if the ray misses every block
     */
    public static @Nullable BlockHitResult clip(HappyGhast ghast, Vec3 from, Vec3 to, Vec3 position,
            Quaterniond rotation) {
        Vec3 localFrom = GhastFrame.toLocal(ghast, from, position, rotation);
        Vec3 localTo = GhastFrame.toLocal(ghast, to, position, rotation);
        BlockHitResult best = null;
        double nearest = Double.MAX_VALUE;
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            BlockPos anchor = block.anchor();
            Vec3 corner = Vec3.atLowerCornerOf(anchor);
            Vec3 start = block.spot().toBlock(localFrom).add(corner);
            // Deck plants stand in the middle of their spot, not shifted at random.
            BlockHitResult hit = block.state().getShape(ghast.level(), anchor)
                    .move(block.state().getOffset(anchor).scale(-1.0)).clip(start, block.spot().toBlock(localTo).add(corner), anchor);
            if (hit != null && hit.getLocation().distanceToSqr(start) < nearest) {
                nearest = hit.getLocation().distanceToSqr(start);
                best = hit;
            }
        }
        return best;
    }
}
