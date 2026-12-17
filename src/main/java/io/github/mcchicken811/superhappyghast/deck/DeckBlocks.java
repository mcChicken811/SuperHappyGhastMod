package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.inertia.BlockMasses;
import io.github.mcchicken811.superhappyghast.inertia.BodyMass;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.BlockEventData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.SavedTick;
import net.minecraft.world.ticks.ScheduledTick;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * One side's working blocks on a ghast. It does for them what a level and its chunks do for blocks in the world, in the
 * same order, so vanilla's and other mods' blocks run their own code.
 *
 * <p>The server's blocks are the real ones, and their changes go to the {@link GhastDeck#DECK} attachment once a tick.
 * A client's follow that attachment, and run ahead of it for what its player does.
 */
public final class DeckBlocks {
    // How long a client trusts its own prediction of a change before going back to what the server last said.
    private static final int PREDICTION_TICKS = 20;

    private final HappyGhast ghast;
    private final DeckRegion region;
    private final Map<BlockPos, DeckBlock> blocks = new HashMap<>();
    private final List<ScheduledTick<Block>> scheduled = new ArrayList<>();
    private final List<ScheduledTick<Block>> running = new ArrayList<>();
    private final Set<BlockEventData> events = new LinkedHashSet<>();
    // Client only: when to stop trusting a predicted cell.
    private final Map<BlockPos, Integer> predicted = new HashMap<>();
    private Deck followed = Deck.EMPTY;
    private boolean dirty;
    private @Nullable AABB bounds;
    private double reach = -1.0;
    // With the version of the block masses it is from.
    private @Nullable BodyMass mass;
    private int massVersion;
    private @Nullable DeckLight light;

    /**
     * Creates the blocks of a ghast, to be filled from its attachments on first use.
     *
     * @param ghast the ghast
     */
    public DeckBlocks(HappyGhast ghast) {
        this.ghast = ghast;
        this.region = new DeckRegion(ghast);
    }

    /**
     * Returns this side's blocks on a ghast, up to date with its attachments.
     *
     * @param ghast the ghast
     * @return the blocks
     */
    public static DeckBlocks of(HappyGhast ghast) {
        DeckBlocks blocks = ((DeckCarrier) ghast).superhappyghast$deckBlocks();
        Deck deck = ghast.getAttachedOrElse(GhastDeck.DECK, Deck.EMPTY);
        if (blocks.followed != deck) {
            blocks.follow(deck);
        }
        return blocks;
    }

    /**
     * Returns the ghasts whose blocks could touch a box. Builds can reach far past a ghast's own hit box, so looking
     * for ghasts in the box would miss some.
     *
     * @param level the level
     * @param box a box in the world
     * @return the ghasts, usually none
     */
    public static List<HappyGhast> near(Level level, AABB box) {
        Set<HappyGhast> carriers = ((DeckLevel) level).superhappyghast$ghastsWithBlocks();
        if (carriers.isEmpty()) {
            return List.of();
        }
        carriers.removeIf(ghast -> ghast.isRemoved() || ghast.level() != level);
        List<HappyGhast> near = new ArrayList<>();
        for (HappyGhast ghast : List.copyOf(carriers)) {
            DeckBlocks blocks = of(ghast);
            double reach = blocks.reach();
            // Cheaper than turning the build's box, for the many entities that are nowhere near.
            if (box.distanceToSqr(ghast.position().add(0.0, GhastFrame.centreHeight(ghast), 0.0)) > reach * reach) {
                continue;
            }
            AABB bounds = blocks.worldBounds();
            if (bounds != null && bounds.intersects(box)) {
                near.add(ghast);
            }
        }
        return near;
    }

    /**
     * Returns the block in a cell.
     *
     * @param cell the cell
     * @return the block, or null if the cell is free
     */
    public @Nullable DeckBlock get(BlockPos cell) {
        return blocks.get(cell);
    }

    /**
     * Returns the state of a cell.
     *
     * @param cell the cell
     * @return the block there, or air
     */
    public BlockState stateAt(BlockPos cell) {
        DeckBlock block = blocks.get(cell);
        return block != null ? block.state() : Blocks.AIR.defaultBlockState();
    }

    /**
     * Returns every block on the ghast.
     *
     * @return the blocks, which blocks running their code can change
     */
    public Collection<DeckBlock> all() {
        return Collections.unmodifiableCollection(blocks.values());
    }

    /**
     * Returns how many blocks count toward {@link DeckGrid#LIMIT}. A piston's head belongs to its piston.
     *
     * @return the number of blocks
     */
    public int count() {
        int count = 0;
        for (DeckBlock block : blocks.values()) {
            if (!block.state().is(Blocks.PISTON_HEAD)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns the brightest light any block on the ghast gives off.
     *
     * @return a light level, 0 for none
     */
    public int light() {
        int light = 0;
        for (DeckBlock block : blocks.values()) {
            light = Math.max(light, block.state().getLightEmission());
        }
        return light;
    }

    /**
     * Returns the light in a cell, from the blocks on the ghast and the world around it. As in the world, no light from
     * outside reaches a solid block's own position. Vanilla's smooth lighting relies on that.
     *
     * @param layer which light
     * @param cell the cell, also one without a block or in the ghast's body
     * @param world the world's light where the cell is now
     * @return a light level from 0 to 15
     */
    public int light(LightLayer layer, BlockPos cell, int world) {
        int outside = DeckGrid.isBody(cell) || DeckLight.isOpaque(stateAt(cell)) ? 0 : world;
        return layer == LightLayer.BLOCK ? Math.max(outside, spreadLight().at(cell)) : outside;
    }

    /**
     * Returns the light from the blocks on the ghast's body, which is drawn with one level all over.
     *
     * @return the average level over its skin
     */
    public int bodyLight() {
        return spreadLight().onBody();
    }

    private DeckLight spreadLight() {
        DeckLight known = light;
        if (known == null) {
            Map<BlockPos, BlockState> states = new HashMap<>();
            blocks.forEach((cell, block) -> states.put(cell, block.state()));
            known = DeckLight.of(states);
            light = known;
        }
        return known;
    }

    /**
     * Returns a box around every block, with room for shapes that rise half a block past their cell, such as fences.
     *
     * @return the box in the ghast's frame, or null if nothing stands on the ghast
     */
    public @Nullable AABB bounds() {
        if (bounds == null) {
            for (BlockPos cell : blocks.keySet()) {
                AABB box = new AABB(cell).expandTowards(0.0, 0.5, 0.0).move(0.0, DeckGrid.TOP, 0.0);
                bounds = bounds == null ? box : bounds.minmax(box);
            }
        }
        return bounds;
    }

    /**
     * Returns an upright box around every block where the ghast is now.
     *
     * @return the box in the world, or null if nothing stands on the ghast
     */
    public @Nullable AABB worldBounds() {
        AABB box = bounds();
        return box != null ? GhastFrame.turnedBox(GhastFrame.toWorld(ghast, box.getCenter()), box,
                GhastFrame.rotation(ghast)) : null;
    }

    /**
     * Returns the mass of the ghast with every block on it. Only the server knows what blocks weigh.
     *
     * @return the mass and inertia, worked out again after any block changed
     */
    public BodyMass mass() {
        BodyMass known = mass;
        if (known == null || massVersion != BlockMasses.version()) {
            known = BodyMass.BARE;
            // In the same order each time, so rounding can't make a difference.
            for (BlockPos cell : new TreeSet<>(blocks.keySet())) {
                known = known.with(BlockMasses.of(stateAt(cell)), cell.getX() + 0.5,
                        cell.getY() + 0.5 + DeckGrid.TOP - BodyMass.BODY / 2.0, cell.getZ() + 0.5);
            }
            mass = known;
            massVersion = BlockMasses.version();
        }
        return known;
    }

    void markDirty() {
        dirty = true;
    }

    // How far the build reaches from the middle of the ghast's body, which it turns about.
    private double reach() {
        if (reach < 0.0) {
            AABB box = bounds();
            Vec3 middle = new Vec3(0.0, GhastFrame.centreHeight(ghast), 0.0);
            reach = box == null ? 0.0 : new Vec3(
                    Math.max(Math.abs(box.minX), Math.abs(box.maxX)),
                    Math.max(Math.abs(box.minY - middle.y), Math.abs(box.maxY - middle.y)),
                    Math.max(Math.abs(box.minZ), Math.abs(box.maxZ))).length();
        }
        return reach;
    }

    private void changed() {
        bounds = null;
        reach = -1.0;
        mass = null;
        light = null;
        Set<HappyGhast> carriers = ((DeckLevel) ghast.level()).superhappyghast$ghastsWithBlocks();
        if (blocks.isEmpty()) {
            carriers.remove(ghast);
        } else {
            carriers.add(ghast);
        }
    }

    // Brings the blocks in line with the attachment after loading, a sync or a direct change.
    private void follow(Deck deck) {
        boolean client = ghast.level().isClientSide();
        DeckData data = !client && !deck.fixtures().isEmpty() ? data() : null;
        Deck current = data != null ? settled(deck, data) : deck;
        followed = current;
        Set<BlockPos> cells = new LinkedHashSet<>(blocks.keySet());
        cells.addAll(current.fixtures().keySet());
        for (BlockPos cell : cells) {
            DeckFixture fixture = DeckGrid.canHold(cell) ? current.get(cell) : null;
            if (client && trustsPrediction(cell, fixture)) {
                continue;
            }
            DeckBlock block = blocks.get(cell);
            if (fixture == null) {
                if (block != null) {
                    blocks.remove(cell);
                    block.setEntity(null);
                }
                continue;
            }
            if (block == null) {
                block = new DeckBlock(this, region, cell);
                blocks.put(block.cell(), block);
            }
            block.follow(fixture, data != null ? data.take(cell) : null);
        }
        changed();
    }

    // Gives blocks from before the deck was a grid their cells, with their contents.
    private Deck settled(Deck deck, DeckData data) {
        Map<BlockPos, BlockPos> moves = DeckKeys.settle(deck.fixtures().keySet());
        if (moves.isEmpty()) {
            return deck;
        }
        Map<BlockPos, DeckFixture> fixtures = new HashMap<>();
        deck.fixtures().forEach((cell, fixture) -> fixtures.put(moves.getOrDefault(cell, cell), fixture));
        data.move(moves);
        DeckStorage storage = ghast.getAttached(GhastDeck.STORAGE);
        if (storage != null) {
            ghast.setAttached(GhastDeck.STORAGE, storage.moved(moves));
        }
        Deck settled = new Deck(fixtures);
        // Set first, so that reading the attachment while it changes finds nothing new to follow.
        followed = settled;
        ghast.setAttached(GhastDeck.DECK, settled);
        return settled;
    }

    // Whether to keep what the client predicted, because the server hasn't answered yet.
    private boolean trustsPrediction(BlockPos cell, @Nullable DeckFixture fixture) {
        Integer until = predicted.get(cell);
        if (until == null) {
            return false;
        }
        BlockState known = fixture != null ? fixture.state() : Blocks.AIR.defaultBlockState();
        if (known == stateAt(cell) || ghast.tickCount > until) {
            predicted.remove(cell);
            return false;
        }
        return true;
    }

    private DeckData data() {
        DeckData data = ghast.getAttachedOrCreate(GhastDeck.DATA);
        data.attach(this);
        for (SavedTick<Block> tick : ghast.getAttachedOrCreate(GhastDeck.TIMERS).attach(this)) {
            schedule(new ScheduledTick<>(tick.type(), region.anchor(tick.pos()),
                    ghast.level().getGameTime() + tick.delay(), tick.priority(), ghast.level().nextSubTickCount()));
        }
        return data;
    }

    /**
     * Changes the block in a cell, as {@code Level.setBlock} does for a block in the world. The client only predicts
     * the change.
     *
     * <p>Anything may be set but liquids and fire, which become air, as long as it doesn't take the ghast past
     * {@link DeckGrid#LIMIT}. {@link GhastDeck#refusal} has the rules for what players place.
     *
     * @param cell the cell
     * @param wanted the new block, or air to remove it
     * @param flags vanilla's block update flags
     * @param updateLimit how far updates to neighbours can spread
     * @return true if the block changed
     */
    public boolean set(BlockPos cell, BlockState wanted, int flags, int updateLimit) {
        BlockState next = wanted.getBlock() instanceof LiquidBlock || wanted.getBlock() instanceof BaseFireBlock
                ? Blocks.AIR.defaultBlockState() : wanted;
        BlockState old = stateAt(cell);
        if (old == next || !DeckGrid.canHold(cell) || old.isAir() && !hasRoomFor(next)) {
            return false;
        }
        Level level = ghast.level();
        BlockPos anchor = region.anchor(cell);
        if (level.isClientSide()) {
            predicted.put(cell.immutable(), ghast.tickCount + PREDICTION_TICKS);
        }
        if (!change(level, cell, anchor, old, next, flags)) {
            return false;
        }
        // The rest is what Level.setBlock does once the chunk has changed.
        if (stateAt(cell) == next) {
            if ((flags & Block.UPDATE_CLIENTS) != 0 && (!level.isClientSide() || (flags & Block.UPDATE_INVISIBLE) == 0)) {
                level.sendBlockUpdated(anchor, old, next, flags);
            }
            if ((flags & Block.UPDATE_NEIGHBORS) != 0) {
                level.updateNeighborsAt(anchor, old.getBlock());
                if (!level.isClientSide() && next.hasAnalogOutputSignal()) {
                    level.updateNeighbourForOutputSignal(anchor, next.getBlock());
                }
            }
            if ((flags & Block.UPDATE_KNOWN_SHAPE) == 0 && updateLimit > 0) {
                int neighbourFlags = flags & ~(Block.UPDATE_NEIGHBORS | Block.UPDATE_SUPPRESS_DROPS);
                old.updateIndirectNeighbourShapes(level, anchor, neighbourFlags, updateLimit - 1);
                next.updateNeighbourShapes(level, anchor, neighbourFlags, updateLimit - 1);
                next.updateIndirectNeighbourShapes(level, anchor, neighbourFlags, updateLimit - 1);
            }
        }
        return true;
    }

    // A piston fills one more cell for a moment while it moves blocks, and then its head keeps it.
    private boolean hasRoomFor(BlockState next) {
        return next.is(Blocks.MOVING_PISTON) || next.is(Blocks.PISTON_HEAD) || count() < DeckGrid.LIMIT;
    }

    // Follows LevelChunk.setBlockState, so blocks see the same calls in the same order.
    private boolean change(Level level, BlockPos cell, BlockPos anchor, BlockState old, BlockState next, int flags) {
        DeckBlock block = blocks.get(cell);
        if (block == null) {
            block = new DeckBlock(this, region, cell);
            blocks.put(block.cell(), block);
        }
        block.setState(next);
        boolean otherBlock = !old.is(next.getBlock());
        boolean movedByPiston = (flags & Block.UPDATE_MOVE_BY_PISTON) != 0;
        if (otherBlock && old.hasBlockEntity() && !next.shouldChangedStateKeepBlockEntity(old)) {
            BlockEntity leaving = block.entity();
            if (leaving != null && !level.isClientSide()
                    && (flags & Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS) == 0) {
                leaving.preRemoveSideEffects(anchor, old);
            }
            block.setEntity(null);
        }
        if (next.isAir()) {
            blocks.remove(cell, block);
            block.setEntity(null);
        }
        changed();
        if ((otherBlock || next.getBlock() instanceof BaseRailBlock) && level instanceof ServerLevel server
                && ((flags & Block.UPDATE_NEIGHBORS) != 0 || movedByPiston)) {
            old.affectNeighborsAfterRemoval(server, anchor, movedByPiston);
        }
        if (!stateAt(cell).is(next.getBlock())) {
            return false;
        }
        if (!level.isClientSide() && (flags & Block.UPDATE_SKIP_ON_PLACE) == 0 && !next.is(DeckRules.INERT)) {
            next.onPlace(level, anchor, old, movedByPiston);
        }
        DeckBlock placed = blocks.get(cell);
        if (placed != null && next.hasBlockEntity() && placed.state().is(next.getBlock())) {
            placed.updateEntity();
        }
        return true;
    }

    /**
     * Schedules a block's tick, as a server level does for a block in the world.
     *
     * @param tick when and where
     */
    public void schedule(ScheduledTick<Block> tick) {
        if (!hasScheduledTick(tick.pos(), tick.type())) {
            scheduled.add(tick);
        }
    }

    /**
     * Returns whether a block waits for a tick.
     *
     * @param anchor the block's position
     * @param type the block that asked for it
     * @return true if it was scheduled and hasn't begun
     */
    public boolean hasScheduledTick(BlockPos anchor, Block type) {
        return contains(scheduled, anchor, type);
    }

    /**
     * Returns whether a block will tick later in the round of ticks that is running now.
     *
     * @param anchor the block's position
     * @param type the block that asked for it
     * @return true if its turn is still to come
     */
    public boolean willTickThisTick(BlockPos anchor, Block type) {
        return contains(running, anchor, type);
    }

    private static boolean contains(List<ScheduledTick<Block>> ticks, BlockPos anchor, Block type) {
        for (ScheduledTick<Block> tick : ticks) {
            if (tick.type() == type && tick.pos().equals(anchor)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Queues a block event, such as a chest's lid opening or a piston pushing, for this tick or the next.
     *
     * @param event the event
     */
    public void queue(BlockEventData event) {
        events.add(event);
    }

    /** Runs every block's own ticks, then sends what changed. Called once a tick on each side. */
    void tick() {
        if (ghast.level() instanceof ServerLevel level) {
            runScheduled(level);
            runEvents(level);
        }
        if (!blocks.isEmpty()) {
            for (DeckBlock block : List.copyOf(blocks.values())) {
                if (blocks.get(block.cell()) == block) {
                    block.tick();
                }
            }
        }
        if (!ghast.level().isClientSide()) {
            publish();
        } else if (predicted.values().stream().anyMatch(until -> ghast.tickCount > until)) {
            follow(followed);
            predicted.values().removeIf(until -> ghast.tickCount > until);
        }
    }

    /** Returns the ticks that blocks are waiting for, at their cells, for saving. */
    List<SavedTick<Block>> waiting() {
        long now = ghast.level().getGameTime();
        return scheduled.stream().map(tick -> new SavedTick<>(tick.type(), region.cell(tick.pos()),
                (int) (tick.triggerTick() - now), tick.priority())).toList();
    }

    private void runScheduled(ServerLevel level) {
        if (scheduled.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        scheduled.stream().filter(tick -> tick.triggerTick() <= now).sorted(ScheduledTick.DRAIN_ORDER)
                .forEach(running::add);
        scheduled.removeAll(running);
        while (!running.isEmpty()) {
            ScheduledTick<Block> tick = running.removeFirst();
            DeckBlock block = blocks.get(region.cell(tick.pos()));
            if (block != null && block.state().is(tick.type())) {
                block.run(() -> block.state().tick(level, tick.pos(), level.getRandom()));
            }
        }
    }

    private void runEvents(ServerLevel level) {
        while (!events.isEmpty()) {
            BlockEventData event = events.iterator().next();
            events.remove(event);
            DeckBlock block = blocks.get(region.cell(event.pos()));
            if (block == null || !block.state().is(event.block())) {
                continue;
            }
            block.run(() -> {
                if (block.state().triggerEvent(level, event.pos(), event.paramA(), event.paramB())) {
                    level.getServer().getPlayerList().broadcast(null, event.pos().getX(), event.pos().getY(),
                            event.pos().getZ(), 64.0, level.dimension(), new ClientboundBlockEventPacket(event.pos(),
                                    event.block(), event.paramA(), event.paramB()));
                }
            });
        }
    }

    /** Puts the server's blocks in the attachment, if clients or a save would see a difference. */
    void publish() {
        if (!dirty) {
            return;
        }
        dirty = false;
        Map<BlockPos, DeckFixture> fixtures = new HashMap<>();
        blocks.forEach((cell, block) -> fixtures.put(cell, block.publish()));
        if (!fixtures.equals(followed.fixtures())) {
            data();
            followed = new Deck(fixtures);
            ghast.setAttached(GhastDeck.DECK, followed);
        }
    }

    /** Writes the contents of every block entity, for saving. */
    void save(Map<BlockPos, CompoundTag> into) {
        blocks.forEach((cell, block) -> {
            CompoundTag tag = block.save();
            if (tag != null) {
                into.put(cell, tag);
            }
        });
    }
}
