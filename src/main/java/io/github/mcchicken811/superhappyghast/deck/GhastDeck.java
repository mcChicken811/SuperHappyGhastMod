package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniondc;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Building on a harnessed Happy Ghast, as on a 4x4x4 block of ground that moves.
 *
 * <p>A player with a block in hand aims at the ghast's top or harnessed sides, or at any block already there, and
 * clicks. Vanilla's own code places, uses and breaks the blocks, in the ghast's {@link DeckRegion}. This class adds the
 * rules: what is too heavy, how many blocks fit, and that blocks and riders keep each other off the seats.
 */
public final class GhastDeck {
    /** What stands on the ghast, saved and synced to every client that sees it. */
    public static final AttachmentType<Deck> DECK = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck"),
            builder -> builder.initializer(() -> Deck.EMPTY)
                    .persistent(Deck.CODEC)
                    .syncWith(Deck.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** What the deck's block entities hold, saved but never synced. */
    static final AttachmentType<DeckData> DATA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_data"),
            builder -> builder.initializer(DeckData::new).persistent(DeckData.CODEC));

    /** What the deck's blocks are waiting for, saved but never synced. */
    static final AttachmentType<DeckTimers> TIMERS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_timers"),
            builder -> builder.initializer(DeckTimers::new).persistent(DeckTimers.CODEC));

    /** Chest contents from before the deck carried working blocks, only read. */
    static final AttachmentType<DeckStorage> STORAGE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck_storage"),
            builder -> builder.initializer(() -> DeckStorage.EMPTY).persistent(DeckStorage.CODEC));

    private static final AABB BODY =
            new AABB(DeckGrid.MIN, 0.0, DeckGrid.MIN, DeckGrid.MAX + 1.0, DeckGrid.TOP, DeckGrid.MAX + 1.0);
    private static final double EPSILON = 1.0E-5;

    private GhastDeck() {}

    /** Registers the attachments, and what clicks on a ghast's body and on blocks that are only for show do. */
    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                use(player, level, player.getItemInHand(hand), hit));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            DeckRegion region = DeckRegion.at(level, pos);
            return region != null && DeckGrid.isBody(region.cell(pos)) ? InteractionResult.FAIL : InteractionResult.PASS;
        });
    }

    /**
     * Returns what stands on a ghast, up to date on the server.
     *
     * @param ghast the ghast
     * @return its blocks, as saved and synced
     */
    public static Deck deck(HappyGhast ghast) {
        if (!ghast.level().isClientSide()) {
            DeckBlocks.of(ghast).publish();
        }
        return ghast.getAttachedOrElse(DECK, Deck.EMPTY);
    }

    /**
     * Returns whether blocks can be placed on a ghast: a living adult in a harness.
     *
     * @param ghast the ghast
     * @return true if it can be built on
     */
    public static boolean canBuildOn(HappyGhast ghast) {
        return ghast.isAlive() && !ghast.isBaby() && !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty();
    }

    /**
     * Returns whether a player's clicks would build, so the crosshair should find the faces of the ghast's body.
     *
     * @param player the player
     * @return true with a block in either hand
     */
    public static boolean isBuilding(Player player) {
        return !player.isSpectator() && player.mayBuild() && (player.getMainHandItem().getItem() instanceof BlockItem
                || player.getOffhandItem().getItem() instanceof BlockItem);
    }

    /**
     * Returns whether blocks close a seat, which keeps riders off it.
     *
     * @param ghast the ghast
     * @param seat a seat from {@link SeatChoice}
     * @return true if a block stands on either square the seat straddles, or right above them
     */
    public static boolean blocksSeat(HappyGhast ghast, int seat) {
        DeckBlocks blocks = DeckBlocks.of(ghast);
        return DeckGrid.seatCells(seat).stream().anyMatch(cell -> blocks.get(cell) != null);
    }

    /**
     * Runs the ghast's blocks for a tick, on either side.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        if (ghast.isAlive()) {
            DeckBlocks.of(ghast).tick();
            DeckBeds.carry(ghast);
        }
    }

    // Vanilla handles most clicks. The ghast's body is only there to build on, on the faces DeckGrid allows, and blocks
    // for show can't be used.
    private static InteractionResult use(Player player, Level level, ItemStack held, BlockHitResult hit) {
        DeckRegion region = DeckRegion.at(level, hit.getBlockPos());
        if (region == null || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos cell = region.cell(hit.getBlockPos());
        boolean body = DeckGrid.isBody(cell);
        if (body && (!DeckGrid.canBuildAgainst(cell, hit.getDirection()) || !canBuildOn(region.ghast()))) {
            return InteractionResult.FAIL;
        }
        if (!(held.getItem() instanceof BlockItem) && (body || isOnlyForShow(level, hit.getBlockPos()))) {
            // Neither a success nor a failure, so vanilla goes on to the other hand.
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        return InteractionResult.PASS;
    }

    /**
     * Returns whether a position holds a ghast's block that is only for show, so that clicking it with a block places
     * that block instead of using this one.
     *
     * @param level the level
     * @param pos the position
     * @return true for a block on a ghast in {@link DeckRules#INERT}
     */
    public static boolean isOnlyForShow(Level level, BlockPos pos) {
        DeckRegion region = DeckRegion.at(level, pos);
        return region != null && region.stateAt(pos).is(DeckRules.INERT);
    }

    /**
     * Returns whether a block item may place its block, and tells the player why not. Vanilla asks this just before it
     * changes the level.
     *
     * @param context where it would be placed
     * @param state the block, or its first half
     * @return true anywhere in the world, and where the rules allow it on a ghast
     */
    public static boolean mayPlace(BlockPlaceContext context, BlockState state) {
        DeckRegion region = DeckRegion.at(context.getLevel(), context.getClickedPos());
        if (region == null) {
            return true;
        }
        Component refusal = refusal(region.ghast(), region.cell(context.getClickedPos()), state,
                context.getItemInHand().getHoverName());
        if (refusal != null && context.getPlayer() instanceof ServerPlayer player) {
            player.sendOverlayMessage(refusal);
        }
        return refusal == null;
    }

    /**
     * Returns why a player can't place a block on a ghast.
     *
     * @param ghast the ghast
     * @param cell the cell
     * @param state the block, or its first half
     * @param name what to call the block
     * @return the message for the player, or null if they can place it
     */
    public static @Nullable Component refusal(HappyGhast ghast, BlockPos cell, BlockState state, Component name) {
        if (!canBuildOn(ghast)) {
            return Component.translatable("deck.superhappyghast.needs_harness");
        }
        if (DeckRules.isTooHeavy(state)) {
            return Component.translatable("deck.superhappyghast.too_heavy", name);
        }
        if (state.is(DeckRules.CANNOT_PLACE)) {
            return Component.translatable("deck.superhappyghast.cannot_place", name);
        }
        DeckBlocks blocks = DeckBlocks.of(ghast);
        List<BlockPos> cells = DeckRules.positions(state, cell);
        for (int seat = 0; seat < SeatChoice.SEATS; seat++) {
            if (GhastSeats.riderIn(ghast, seat) != null
                    && DeckGrid.seatCells(seat).stream().anyMatch(cells::contains)) {
                return Component.translatable("deck.superhappyghast.seat_taken");
            }
        }
        if (!cells.stream().allMatch(DeckGrid::canHold)) {
            return Component.translatable("deck.superhappyghast.too_far");
        }
        long added = cells.stream().filter(filled -> blocks.get(filled) == null).count();
        return added > 0 && blocks.count() + added > DeckGrid.LIMIT
                ? Component.translatable("deck.superhappyghast.full", DeckGrid.LIMIT) : null;
    }

    /**
     * Returns whether anyone stands in the way of a block on a ghast. The ghast and its riders don't: the seats have
     * their own rule.
     *
     * @param level the level
     * @param shape the block's shape in the ghast's region
     * @return true if a player, mob or other thing that stops building is in the way
     */
    public static boolean isObstructed(Level level, VoxelShape shape) {
        AABB whole = shape.bounds();
        DeckRegion region = DeckRegion.at(level, whole.getCenter().x, whole.minY, whole.getCenter().z);
        if (region == null) {
            return false;
        }
        HappyGhast ghast = region.ghast();
        Quaterniondc back = GhastFrame.rotation(ghast).conjugate();
        for (Entity entity : level.getEntities(ghast, whole)) {
            if (entity.isRemoved() || !entity.blocksBuilding || entity.getRootVehicle() == ghast) {
                continue;
            }
            // Boxes turned either way are a little too large, so both must touch.
            AABB box = entity.getBoundingBox();
            AABB turned = GhastFrame.turnedBox(region.fromWorld(box.getCenter()), box, back);
            for (AABB part : shape.toAabbs()) {
                if (turned.intersects(part.deflate(EPSILON)) && region.toWorld(part.deflate(EPSILON)).intersects(box)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Drops for a block that goes with its ghast: what a Silk Touch pickaxe would get, which keeps a shulker box's
    // contents. Blocks that don't drop themselves even then, such as spawners, still come back, except what is left of
    // a cake. A door or a bed comes back once, not for each half.
    private static List<ItemStack> itemsOf(DeckBlock block, ServerLevel level) {
        BlockState state = block.state();
        ItemStack silkTouch = new ItemStack(Items.NETHERITE_PICKAXE);
        silkTouch.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = Block.getDrops(state, level, block.anchor(), block.entity(), null, silkTouch)
                .stream().filter(stack -> !stack.isEmpty()).toList();
        Item own = state.getBlock().asItem();
        boolean partial = state.getValueOrElse(BlockStateProperties.BITES, 0) > 0
                || state.getValueOrElse(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)
                        == DoubleBlockHalf.UPPER
                || state.hasProperty(BlockStateProperties.BED_PART);
        return own == Items.AIR || partial || drops.stream().anyMatch(stack -> stack.is(own)) ? drops
                : List.of(new ItemStack(own));
    }

    /**
     * Drops every block and its contents, as a dying horse drops its chest.
     *
     * @param ghast the dying ghast
     * @param level its level
     */
    public static void dropAll(HappyGhast ghast, ServerLevel level) {
        for (DeckBlock block : List.copyOf(DeckBlocks.of(ghast).all())) {
            for (ItemStack stack : itemsOf(block, level)) {
                ghast.spawnAtLocation(level, stack);
            }
            // Without updates, so that a torch doesn't also pop off the wall that just went.
            level.setBlock(block.anchor(), Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        // A dying ghast doesn't tick its blocks, so nothing else would tell clients.
        DeckBlocks.of(ghast).publish();
    }

    // Puts the contents of a chest saved by an early version into its block entity.
    static void moveOldStorage(HappyGhast ghast, BlockPos cell, Container container) {
        DeckStorage storage = ghast.getAttached(STORAGE);
        if (storage == null || !storage.slots().containsKey(cell)) {
            return;
        }
        List<ItemStack> items = storage.get(cell, container.getContainerSize());
        for (int slot = 0; slot < items.size(); slot++) {
            container.setItem(slot, items.get(slot).copy());
        }
        ghast.setAttached(STORAGE, storage.with(cell, List.of()));
    }

    /**
     * Returns the nearest thing to click on a ghast along a ray, as block code sees it: a block, or the square of the
     * body that the ray meets on a face that takes blocks, which is the top or a harnessed side other than the front.
     * The body hides what is behind it.
     *
     * @param ghast the ghast
     * @param from the ray's start in the world
     * @param to the ray's end in the world
     * @param position the ghast's position, as drawn
     * @param rotation the ghast's rotation, as drawn
     * @param context who aims
     * @param building whether to find the body's faces too, if the ghast can be built on
     * @return a hit in the ghast's region, or null if the ray misses everything
     */
    public static @Nullable BlockHitResult clip(HappyGhast ghast, Vec3 from, Vec3 to, Vec3 position,
            Quaterniondc rotation, CollisionContext context, boolean building) {
        DeckRegion region = new DeckRegion(ghast);
        Vec3 start = GhastFrame.toLocal(ghast, from, position, rotation);
        Vec3 end = GhastFrame.toLocal(ghast, to, position, rotation);
        Vec3 regionStart = region.fromLocal(start);
        Vec3 regionEnd = region.fromLocal(end);
        BlockHitResult best = null;
        double nearest = Double.MAX_VALUE;
        // Vanilla's clip says which face the ray goes in by. A ray that starts inside the body meets none.
        BlockHitResult body = AABB.clip(List.of(BODY), start, end, BlockPos.ZERO);
        if (body != null) {
            nearest = body.getLocation().distanceToSqr(start);
            BlockPos square = bodyCell(body.getLocation(), body.getDirection());
            if (building && DeckGrid.canBuildAgainst(square, body.getDirection()) && canBuildOn(ghast)) {
                best = new BlockHitResult(region.fromLocal(body.getLocation()), body.getDirection(),
                        region.anchor(square), false);
            }
        }
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            BlockPos anchor = block.anchor();
            // Plants stand in the middle of their cell, not shifted at random.
            BlockHitResult hit = block.state().getShape(ghast.level(), anchor, context)
                    .move(block.state().getOffset(anchor).scale(-1.0)).clip(regionStart, regionEnd, anchor);
            if (hit != null && hit.getLocation().distanceToSqr(regionStart) < nearest) {
                nearest = hit.getLocation().distanceToSqr(regionStart);
                best = hit;
            }
        }
        return best;
    }

    // The cell of the body under a point on one of its faces.
    private static BlockPos bodyCell(Vec3 point, Direction face) {
        Vec3 inside = point.subtract(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        return new BlockPos(square(inside.x),
                Math.clamp((int) Math.floor(inside.y - DeckGrid.TOP), DeckGrid.BODY_BOTTOM, -1), square(inside.z));
    }

    private static int square(double coordinate) {
        return Math.clamp((int) Math.floor(coordinate), DeckGrid.MIN, DeckGrid.MAX);
    }
}
