package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One working block on a deck: its state, its block entity and its pending ticks. It does for a deck spot what a chunk
 * does for a position, so vanilla's and other mods' blocks run their own code there.
 */
public final class DeckBlock {
    // Vanilla animates each block near the player about once in this many ticks.
    private static final int ANIMATION_INTERVAL = 44;

    private final DeckBlocks deck;
    private final DeckCell cell;
    private final BlockPos anchor;
    private final List<PendingTick> pendingTicks = new ArrayList<>();
    private ItemStack item;
    private BlockState state = Blocks.AIR.defaultBlockState();
    private @Nullable BlockEntity entity;
    private CompoundTag clientData = new CompoundTag();
    private boolean dirty;
    private boolean broken;

    DeckBlock(DeckBlocks deck, DeckCell cell, ItemStack item) {
        this.deck = deck;
        this.cell = cell;
        this.anchor = cell.anchor();
        this.item = item;
    }

    /**
     * Returns where the block stands.
     *
     * @return the spot
     */
    public DeckSpot spot() {
        return cell.spot();
    }

    /**
     * Returns the block's cell of the level.
     *
     * @return the cell
     */
    public DeckCell cell() {
        return cell;
    }

    /**
     * Returns the position block code sees.
     *
     * @return the cell's anchor
     */
    public BlockPos anchor() {
        return anchor;
    }

    /**
     * Returns the block.
     *
     * @return its state
     */
    public BlockState state() {
        return state;
    }

    /**
     * Returns the block's block entity.
     *
     * @return the block entity, or null if the block has none
     */
    public @Nullable BlockEntity entity() {
        return entity;
    }

    /**
     * Returns the item that placed the block.
     *
     * @return one of the item
     */
    public ItemStack item() {
        return item;
    }

    /**
     * Returns whether the block failed to tick and so stopped ticking.
     *
     * @return true after an error in the block's own code
     */
    public boolean isBroken() {
        return broken;
    }

    private Level level() {
        return cell.ghast().level();
    }

    /** Remembers to send the block to clients at the end of the tick. */
    public void markDirty() {
        dirty = true;
    }

    boolean takeDirty() {
        boolean wasDirty = dirty;
        dirty = false;
        return wasDirty;
    }

    // Sets the block without side effects, from loaded or synced data.
    void follow(DeckFixture fixture, @Nullable CompoundTag saved) {
        if (!level().isClientSide()) {
            item = fixture.item();
        }
        if (state != fixture.state()) {
            state = fixture.state();
            updateEntity();
            broken = false;
        }
        BlockEntity target = entity;
        if (target == null) {
            return;
        }
        if (saved != null) {
            load(target, saved);
            dirty = true;
        } else if (level().isClientSide() && !fixture.clientData().equals(clientData)) {
            clientData = fixture.clientData();
            load(target, clientData);
        }
        if (target instanceof Container container && !level().isClientSide()) {
            GhastDeck.moveOldStorage(cell, container);
        }
    }

    private void load(BlockEntity target, CompoundTag tag) {
        try (ProblemReporter.ScopedCollector problems =
                new ProblemReporter.ScopedCollector(target.problemPath(), SuperHappyGhast.LOGGER)) {
            target.loadWithComponents(TagValueInput.create(problems, level().registryAccess(), tag));
        }
    }

    // Follows LevelChunk.setBlockState, so blocks see the same calls in the same order.
    boolean change(BlockState next, int flags) {
        BlockState old = state;
        if (old == next) {
            return false;
        }
        Level level = level();
        boolean otherBlock = !old.is(next.getBlock());
        if (otherBlock && old.hasBlockEntity() && !next.shouldChangedStateKeepBlockEntity(old)) {
            BlockEntity leaving = entity;
            if (leaving != null && !level.isClientSide() && (flags & Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS) == 0) {
                leaving.preRemoveSideEffects(anchor, old);
            }
            dropEntity();
        }
        state = next;
        if (next.isAir()) {
            deck.removed(this);
        } else if (otherBlock && !old.isAir()) {
            // A block that became another one, such as a stripped log, is taken back as that.
            ItemStack became = new ItemStack(next.getBlock());
            if (!became.is(Items.AIR) && !became.is(item.getItem())) {
                item = became;
            }
        }
        if (otherBlock && level instanceof ServerLevel server && (flags & Block.UPDATE_NEIGHBORS) != 0) {
            old.affectNeighborsAfterRemoval(server, anchor, false);
        }
        if (!level.isClientSide() && (flags & Block.UPDATE_SKIP_ON_PLACE) == 0) {
            next.onPlace(level, anchor, old, false);
        }
        if (state == next) {
            updateEntity();
        }
        broken = false;
        dirty = true;
        return true;
    }

    private void updateEntity() {
        BlockEntity current = entity;
        if (current != null && state.hasBlockEntity() && current.isValidBlockState(state)) {
            setEntityState(current, state);
            return;
        }
        dropEntity();
        if (state.getBlock() instanceof EntityBlock block) {
            BlockEntity created = block.newBlockEntity(anchor, state);
            if (created != null) {
                created.setLevel(level());
                entity = created;
            }
        }
    }

    @SuppressWarnings("deprecation") // Vanilla's chunks call this too.
    private static void setEntityState(BlockEntity entity, BlockState state) {
        entity.setBlockState(state);
    }

    private void dropEntity() {
        BlockEntity leaving = entity;
        if (leaving != null) {
            entity = null;
            clientData = new CompoundTag();
            leaving.setRemoved();
        }
    }

    void discard() {
        state = Blocks.AIR.defaultBlockState();
        dropEntity();
    }

    DeckFixture publish() {
        BlockEntity current = entity;
        if (current != null) {
            clientData = current.getUpdateTag(level().registryAccess());
        }
        return new DeckFixture(state, item, clientData);
    }

    @Nullable CompoundTag save() {
        BlockEntity current = entity;
        return current != null ? current.saveWithoutMetadata(level().registryAccess()) : null;
    }

    /**
     * Runs the block's scheduled tick later, as {@code Level.scheduleTick} does.
     *
     * @param block the block that asked, whose tick is dropped if another has replaced it
     * @param delay the delay in ticks
     */
    public void schedule(Block block, int delay) {
        for (PendingTick pending : pendingTicks) {
            if (pending.block == block) {
                return;
            }
        }
        pendingTicks.add(new PendingTick(block, level().getGameTime() + delay));
    }

    void tick() {
        if (broken || state.is(DeckRules.INERT)) {
            return;
        }
        // An error here would otherwise stop the whole ghast from ticking, and crash the world each time it loads.
        try {
            runPendingTicks();
            BlockEntity current = entity;
            if (current != null) {
                tickEntity(current);
            }
            if (level().isClientSide() && level().getRandom().nextInt(ANIMATION_INTERVAL) == 0) {
                state.getBlock().animateTick(state, level(), anchor, level().getRandom());
            }
        } catch (RuntimeException e) {
            broken = true;
            SuperHappyGhast.LOGGER.error("{} failed to tick on a Happy Ghast's deck and won't tick there again",
                    BuiltInRegistries.BLOCK.getKey(state.getBlock()), e);
        }
    }

    private void runPendingTicks() {
        if (pendingTicks.isEmpty() || !(level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        List<PendingTick> due = pendingTicks.stream().filter(pending -> pending.time <= now).toList();
        pendingTicks.removeAll(due);
        for (PendingTick pending : due) {
            if (state.is(pending.block)) {
                state.tick(level, anchor, level.getRandom());
            }
        }
    }

    @SuppressWarnings("unchecked") // The ticker is made for this block entity's own type.
    private <T extends BlockEntity> void tickEntity(T current) {
        BlockEntityTicker<T> ticker = state.getTicker(level(), (BlockEntityType<T>) current.getType());
        if (ticker != null) {
            ticker.tick(level(), anchor, state, current);
        }
    }

    /**
     * Runs a block event, such as a chest's lid opening, and tells clients.
     *
     * @param block the block that asked
     * @param a the event's first value
     * @param b the event's second value
     * @return true if the block handled it
     */
    public boolean event(Block block, int a, int b) {
        return state.is(block) && state.triggerEvent(level(), anchor, a, b);
    }

    /**
     * Returns the ghast carrying the block.
     *
     * @return the ghast
     */
    public HappyGhast ghast() {
        return cell.ghast();
    }

    private record PendingTick(Block block, long time) {}
}
