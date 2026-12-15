package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * The region of the level where a ghast's blocks live as far as block code is concerned.
 *
 * <p>Block code needs a {@link BlockPos}, but a ghast moves freely. So each ghast has a region of fixed positions, far
 * above the height limit of any normal world. Each {@link DeckGrid} cell has one position there, its anchor, and
 * neighbouring cells have neighbouring anchors, so blocks on one ghast see and affect each other. Vanilla answers for
 * such positions with air and refuses to change them. The mod's mixins answer instead, so block code, menus and packets
 * find the deck's blocks there, while anything the mod doesn't handle stays harmless. Sounds, particles and entities
 * that block code makes in a region are moved to the ghast.
 *
 * <p>The region is worked out from the ghast's entity id, so both sides agree on it without syncing. A region is the
 * ghast's frame moved as a whole, so one conversion fits every block in it.
 *
 * @param ghast the ghast
 */
public record DeckRegion(HappyGhast ghast) {
    /** Regions lie above this height. In a world built higher than this, which needs a data pack, decks stay empty. */
    public static final int FLOOR = 1920;

    // The first layer's height. A build reaches from 54 below it to 49 above, and packed positions end at 2047.
    private static final int TOP_Y = 1985;
    private static final int SIZE = 128;
    // Keeps regions away from the world's spawn, which servers can protect. Together with the id's bits it also keeps
    // them within 21 million blocks, inside the largest world border.
    private static final int OFFSET = 4_000_000;
    private static final int LOW_BITS = 17;
    private static final int LOW_MASK = (1 << LOW_BITS) - 1;

    /**
     * Returns whether a height is among the regions, as a quick first check.
     *
     * @param y a height
     * @return true if it is above any normal world
     */
    public static boolean inRegions(double y) {
        return y > FLOOR;
    }

    /**
     * Returns the region around a block position.
     *
     * @param level the level
     * @param pos the position
     * @return the region, or null if the position isn't in a loaded ghast's region
     */
    public static @Nullable DeckRegion at(Level level, BlockPos pos) {
        return inRegions(pos.getY()) ? find(level, pos.getX(), pos.getZ()) : null;
    }

    /**
     * Returns the region around a point.
     *
     * @param level the level
     * @param x the point's x
     * @param y the point's y
     * @param z the point's z
     * @return the region, or null if the point isn't in a loaded ghast's region
     */
    public static @Nullable DeckRegion at(Level level, double x, double y, double z) {
        return inRegions(y) ? find(level, (int) Math.floor(x), (int) Math.floor(z)) : null;
    }

    private static @Nullable DeckRegion find(Level level, int x, int z) {
        int column = Math.floorDiv(x - OFFSET, SIZE);
        int row = Math.floorDiv(z - OFFSET, SIZE);
        if (column < 0 || column > LOW_MASK || row < 0 || row >= 1 << (Integer.SIZE - LOW_BITS)
                || level.getMaxY() >= FLOOR) {
            return null;
        }
        return level.getEntity(row << LOW_BITS | column) instanceof HappyGhast ghast ? new DeckRegion(ghast) : null;
    }

    private int originX() {
        return OFFSET + (ghast.getId() & LOW_MASK) * SIZE + SIZE / 2;
    }

    private int originZ() {
        return OFFSET + (ghast.getId() >>> LOW_BITS) * SIZE + SIZE / 2;
    }

    /**
     * Returns the position that stands for a cell.
     *
     * @param cell the cell in the grid
     * @return its anchor
     */
    public BlockPos anchor(BlockPos cell) {
        return cell.offset(originX(), TOP_Y, originZ());
    }

    /**
     * Returns the cell that a position stands for.
     *
     * @param anchor a position in this region
     * @return the cell in the grid
     */
    public BlockPos cell(BlockPos anchor) {
        return anchor.offset(-originX(), -TOP_Y, -originZ());
    }

    /**
     * Returns the block at a position in this region.
     *
     * @param anchor the position
     * @return the block, or null if nothing stands there
     */
    public @Nullable DeckBlock block(BlockPos anchor) {
        return DeckBlocks.of(ghast).get(cell(anchor));
    }

    /**
     * Returns what block code sees at a position in this region.
     *
     * @param anchor the position
     * @return the deck's block, solid ground in the ghast's body, and otherwise air
     */
    public BlockState stateAt(BlockPos anchor) {
        BlockPos cell = cell(anchor);
        if (DeckGrid.isBody(cell)) {
            return Blocks.DIRT.defaultBlockState();
        }
        return DeckBlocks.of(ghast).stateAt(cell);
    }

    /**
     * Converts a point in this region into the ghast's frame.
     *
     * @param point the point as block code sees it
     * @return the point as left, up and forward from the ghast's feet
     */
    public Vec3 toLocal(Vec3 point) {
        return point.subtract(originX(), TOP_Y - DeckGrid.TOP, originZ());
    }

    /**
     * Converts a point in the ghast's frame into this region.
     *
     * @param local the point as left, up and forward from the ghast's feet
     * @return the point as block code sees it
     */
    public Vec3 fromLocal(Vec3 local) {
        return local.add(originX(), TOP_Y - DeckGrid.TOP, originZ());
    }

    /**
     * Converts a point in this region to where it is on the ghast.
     *
     * @param x the point's x
     * @param y the point's y
     * @param z the point's z
     * @return the point in the world
     */
    public Vec3 toWorld(double x, double y, double z) {
        return GhastFrame.toWorld(ghast, toLocal(new Vec3(x, y, z)));
    }

    /**
     * Converts a point in the world to where it is for this region's blocks.
     *
     * @param point the point in the world
     * @return the point as block code sees it
     */
    public Vec3 fromWorld(Vec3 point) {
        return fromLocal(GhastFrame.toLocal(ghast, point));
    }

    /**
     * Returns where a point in the world is for code that compares it with a block's position.
     *
     * @param level the level
     * @param block the block's position
     * @param point the point in the world
     * @return the point in the block's region, or the point itself for a block in the world
     */
    public static Vec3 nextTo(@Nullable Level level, BlockPos block, Vec3 point) {
        DeckRegion region = level != null ? at(level, block) : null;
        return region == null ? point : region.fromWorld(point);
    }

    /**
     * Returns the centre of a block on the ghast.
     *
     * @param anchor the block's position in this region
     * @return the centre in the world
     */
    public Vec3 centre(BlockPos anchor) {
        return toWorld(anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5);
    }

    /**
     * Turns a direction in this region into the world.
     *
     * @param direction a direction as block code sees it
     * @return the direction in the world
     */
    public Vec3 directionToWorld(Vec3 direction) {
        Vector3d turned = GhastFrame.rotation(ghast).transform(new Vector3d(direction.x, direction.y, direction.z));
        return new Vec3(turned.x, turned.y, turned.z);
    }

    /**
     * Converts a box in this region to the smallest upright box around it in the world.
     *
     * @param box the box
     * @return the box in the world
     */
    public AABB toWorld(AABB box) {
        Vec3 centre = box.getCenter();
        return GhastFrame.turnedBox(toWorld(centre.x, centre.y, centre.z), box, GhastFrame.rotation(ghast));
    }

    /**
     * Moves a box from a region to the world, and leaves any other box alone.
     *
     * @param level the level
     * @param box a box
     * @return the box to search instead
     */
    public static AABB relocate(Level level, AABB box) {
        if (!inRegions(box.minY)) {
            return box;
        }
        Vec3 centre = box.getCenter();
        DeckRegion region = at(level, centre.x, box.minY, centre.z);
        return region != null ? region.toWorld(box) : box;
    }
}
