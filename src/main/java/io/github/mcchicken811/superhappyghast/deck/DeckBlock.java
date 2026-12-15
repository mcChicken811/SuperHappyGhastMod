package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * One working block on a ghast, with its block entity. {@link DeckBlocks} changes it and runs its ticks, as a chunk
 * does for a block in the world.
 */
public final class DeckBlock {
    // Vanilla animates each block near the player about once in this many ticks.
    private static final int ANIMATION_INTERVAL = 44;

    private final DeckBlocks deck;
    private final DeckRegion region;
    private final BlockPos cell;
    private final BlockPos anchor;
    private BlockState state = Blocks.AIR.defaultBlockState();
    private @Nullable BlockEntity entity;
    private CompoundTag clientData = new CompoundTag();
    private @Nullable DeckFixture published;
    private boolean broken;
    private @Nullable List<AABB> solidParts;
    private @Nullable BlockState solidState;

    DeckBlock(DeckBlocks deck, DeckRegion region, BlockPos cell) {
        this.deck = deck;
        this.region = region;
        this.cell = cell.immutable();
        this.anchor = region.anchor(cell);
    }

    /**
     * Returns where the block stands.
     *
     * @return its {@link DeckGrid} cell
     */
    public BlockPos cell() {
        return cell;
    }

    /**
     * Returns the ghast's region of the level.
     *
     * @return the region
     */
    public DeckRegion region() {
        return region;
    }

    /**
     * Returns the position block code sees.
     *
     * @return the cell's anchor in the region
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
     * Returns the ghast carrying the block.
     *
     * @return the ghast
     */
    public HappyGhast ghast() {
        return region.ghast();
    }

    /**
     * Returns whether the block failed to tick and so stopped ticking.
     *
     * @return true after an error in the block's own code
     */
    public boolean isBroken() {
        return broken;
    }

    /**
     * Returns the block's outline in the ghast's frame. Plants stand in the middle of their cell, where vanilla would
     * shift them at random.
     *
     * @param context who looks at it
     * @return the outline, as left, up and forward from the ghast's feet
     */
    public VoxelShape outline(CollisionContext context) {
        return inFrame(state.getShape(level(), anchor, context));
    }

    /**
     * Returns the boxes the block collides with, in the ghast's frame. Most blocks keep theirs until they change.
     *
     * @param context who touches it
     * @return the boxes, as left, up and forward from the ghast's feet. Empty for a block to walk through.
     */
    List<AABB> solidParts(CollisionContext context) {
        if (state.getBlock().hasDynamicShape()) {
            return collision(context).toAabbs();
        }
        List<AABB> parts = solidParts;
        if (parts == null || solidState != state) {
            parts = List.copyOf(collision(CollisionContext.empty()).toAabbs());
            solidParts = parts;
            solidState = state;
        }
        return parts;
    }

    /**
     * Returns what the block collides with, in the ghast's frame. {@code GhastFrame} turns it into the world.
     *
     * @param context who touches it
     * @return the shape, as left, up and forward from the ghast's feet. Empty for a block to walk through.
     */
    public VoxelShape collision(CollisionContext context) {
        return inFrame(state.getCollisionShape(level(), anchor, context));
    }

    private VoxelShape inFrame(VoxelShape shape) {
        Vec3 shift = state.getOffset(anchor);
        return shape.move(cell.getX() - shift.x, cell.getY() + DeckGrid.TOP - shift.y, cell.getZ() - shift.z);
    }

    private Level level() {
        return region.ghast().level();
    }

    /** Forgets what clients were last told about the block, so that they are told again. */
    public void markDirty() {
        published = null;
        deck.markDirty();
    }

    // Sets the block without side effects, from loaded or synced data.
    void follow(DeckFixture fixture, @Nullable CompoundTag saved) {
        if (state != fixture.state()) {
            state = fixture.state();
            updateEntity();
            broken = false;
        }
        published = fixture;
        BlockEntity target = entity;
        if (target == null) {
            return;
        }
        if (saved != null) {
            load(target, saved);
            markDirty();
        } else if (level().isClientSide() && !fixture.clientData().equals(clientData)) {
            clientData = fixture.clientData();
            load(target, clientData);
        }
        if (target instanceof Container container && !level().isClientSide()) {
            GhastDeck.moveOldStorage(ghast(), cell, container);
        }
    }

    private void load(BlockEntity target, CompoundTag tag) {
        try (ProblemReporter.ScopedCollector problems =
                new ProblemReporter.ScopedCollector(target.problemPath(), SuperHappyGhast.LOGGER)) {
            target.loadWithComponents(TagValueInput.create(problems, level().registryAccess(), tag));
        }
    }

    void setState(BlockState next) {
        state = next;
        broken = false;
        markDirty();
    }

    /** Gives the block the block entity it needs, keeping the one it has if that still fits. */
    void updateEntity() {
        BlockEntity current = entity;
        if (current != null && state.hasBlockEntity() && current.isValidBlockState(state)) {
            setEntityState(current, state);
            return;
        }
        setEntity(state.getBlock() instanceof EntityBlock block ? block.newBlockEntity(anchor, state) : null);
    }

    @SuppressWarnings("deprecation") // Vanilla's chunks call this too.
    private static void setEntityState(BlockEntity entity, BlockState state) {
        entity.setBlockState(state);
    }

    /**
     * Replaces the block's block entity, as {@code Level.setBlockEntity} and {@code removeBlockEntity} do.
     *
     * @param next the new one, or null for none
     */
    public void setEntity(@Nullable BlockEntity next) {
        BlockEntity leaving = entity;
        entity = next;
        if (leaving != null && leaving != next) {
            clientData = new CompoundTag();
            leaving.setRemoved();
        }
        if (next != null) {
            next.setLevel(level());
            next.clearRemoved();
        }
        markDirty();
    }

    /**
     * Returns what clients need to know about the block.
     *
     * @return the same value as last time if nothing changed
     */
    DeckFixture publish() {
        DeckFixture current = published;
        if (current == null) {
            BlockEntity shown = entity;
            if (shown != null) {
                clientData = shown.getUpdateTag(level().registryAccess());
            }
            current = new DeckFixture(state, clientData);
            published = current;
        }
        return current;
    }

    @Nullable CompoundTag save() {
        BlockEntity current = entity;
        return current != null ? current.saveWithoutMetadata(level().registryAccess()) : null;
    }

    /** Ticks the block's block entity, and on the client its animation. */
    void tick() {
        run(() -> {
            BlockEntity current = entity;
            if (current != null) {
                tickEntity(current);
            }
            if (level().isClientSide() && level().getRandom().nextInt(ANIMATION_INTERVAL) == 0) {
                state.getBlock().animateTick(state, level(), anchor, level().getRandom());
            }
        });
    }

    /**
     * Runs some of the block's own code, unless the block is only for show. If it fails, the block stops ticking. An
     * error would otherwise stop the whole ghast from ticking, and crash the world each time it loads.
     */
    void run(Runnable code) {
        if (broken || state.is(DeckRules.INERT)) {
            return;
        }
        try {
            code.run();
        } catch (RuntimeException e) {
            broken = true;
            SuperHappyGhast.LOGGER.error("{} failed to tick on a Happy Ghast's deck and won't tick there again",
                    BuiltInRegistries.BLOCK.getKey(state.getBlock()), e);
        }
    }

    @SuppressWarnings("unchecked") // The ticker is made for this block entity's own type.
    private <T extends BlockEntity> void tickEntity(T current) {
        BlockEntityTicker<T> ticker = state.getTicker(level(), (BlockEntityType<T>) current.getType());
        if (ticker != null) {
            ticker.tick(level(), anchor, state, current);
        }
    }
}
