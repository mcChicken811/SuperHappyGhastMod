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
 * The cell of the level where a deck spot's block lives as far as block code is concerned.
 *
 * <p>Block code needs a {@link BlockPos}, but a ghast moves freely. So each spot has a fixed block position, its
 * anchor, far above the height any world can have. Vanilla answers for such positions with air and refuses to change
 * them. The mod's mixins ask this class first, so block code, menus and packets find the deck's block there, while
 * anything the mod doesn't handle stays harmless. Nearby positions in the cell are empty, with solid ground below the
 * block. Sounds, particles and entities that block code makes near an anchor are moved to the block on the ghast.
 *
 * <p>The anchor is worked out from the ghast's entity id and the spot, so both sides agree on it without syncing.
 *
 * @param ghast the ghast
 * @param spot the spot
 */
public record DeckCell(HappyGhast ghast, DeckSpot spot) {
    /** Every anchor's height. A world's height limit is at most 2032, and packed positions end at 2047. */
    public static final int ANCHOR_Y = 2040;

    private static final int LOWEST = 2032;
    private static final int SIZE = 16;
    // Keeps cells away from the world's spawn, which servers can protect.
    private static final int OFFSET = 4_000_000;
    private static final int LOW_BITS = 20;
    private static final int LOW_MASK = (1 << LOW_BITS) - 1;

    /**
     * Returns whether a height is among the cells, as a quick first check.
     *
     * @param y a height
     * @return true if it is above any world
     */
    public static boolean inCells(double y) {
        return y > LOWEST;
    }

    /**
     * Returns the block position that stands for this cell's spot.
     *
     * @return the anchor
     */
    public BlockPos anchor() {
        int id = ghast.getId();
        return new BlockPos(OFFSET + (id & LOW_MASK) * SIZE, ANCHOR_Y,
                OFFSET + ((id >>> LOW_BITS) * SIZE + spot.ordinal()) * SIZE);
    }

    /**
     * Returns the cell around a block position.
     *
     * @param level the level
     * @param pos the position
     * @return the cell, or null if the position isn't in one of a loaded ghast's cells
     */
    public static @Nullable DeckCell at(Level level, BlockPos pos) {
        return inCells(pos.getY()) ? find(level, pos.getX(), pos.getZ()) : null;
    }

    /**
     * Returns the cell around a point.
     *
     * @param level the level
     * @param x the point's x
     * @param y the point's y
     * @param z the point's z
     * @return the cell, or null if the point isn't in one of a loaded ghast's cells
     */
    public static @Nullable DeckCell at(Level level, double x, double y, double z) {
        return inCells(y) ? find(level, (int) Math.floor(x), (int) Math.floor(z)) : null;
    }

    private static @Nullable DeckCell find(Level level, int x, int z) {
        int column = Math.floorDiv(x - OFFSET + SIZE / 2, SIZE);
        int row = Math.floorDiv(z - OFFSET + SIZE / 2, SIZE);
        if (column < 0 || column > LOW_MASK || row < 0 || row % SIZE >= DeckSpot.values().length) {
            return null;
        }
        return level.getEntity((row / SIZE) << LOW_BITS | column) instanceof HappyGhast ghast
                ? new DeckCell(ghast, DeckSpot.values()[row % SIZE]) : null;
    }

    /**
     * Returns the block standing in this cell.
     *
     * @return the block, or null if the spot is free
     */
    public @Nullable DeckBlock block() {
        return DeckBlocks.of(ghast).get(spot);
    }

    /**
     * Returns what block code sees at a position in this cell.
     *
     * @param pos the position
     * @return the deck's block at the anchor, solid ground below it, and otherwise air
     */
    public BlockState stateAt(BlockPos pos) {
        BlockPos anchor = anchor();
        if (pos.equals(anchor)) {
            DeckBlock block = block();
            return block != null ? block.state() : Blocks.AIR.defaultBlockState();
        }
        return pos.equals(anchor.below()) ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /**
     * Converts a point in this cell to where it is on the ghast.
     *
     * @param x the point's x
     * @param y the point's y
     * @param z the point's z
     * @return the point in the world
     */
    public Vec3 toWorld(double x, double y, double z) {
        BlockPos anchor = anchor();
        return GhastFrame.toWorld(ghast, spot.fromBlock(new Vec3(x - anchor.getX(), y - anchor.getY(),
                z - anchor.getZ())));
    }

    /**
     * Returns where a point in the world is for code that compares it with a block's position.
     *
     * @param level the level
     * @param block the block's position
     * @param point the point in the world
     * @return the point in the block's cell, or the point itself for a block in the world
     */
    public static Vec3 nextTo(@Nullable Level level, BlockPos block, Vec3 point) {
        DeckCell cell = level != null ? at(level, block) : null;
        return cell == null ? point : cell.spot.toBlock(GhastFrame.toLocal(cell.ghast, point))
                .add(Vec3.atLowerCornerOf(cell.anchor()));
    }

    /**
     * Returns the block's centre on the ghast.
     *
     * @return the centre in the world
     */
    public Vec3 centre() {
        return GhastFrame.toWorld(ghast, spot.fromBlock(new Vec3(0.5, 0.5, 0.5)));
    }

    /**
     * Turns a direction in this cell into the world.
     *
     * @param direction a direction as block code sees it
     * @return the direction in the world
     */
    public Vec3 directionToWorld(Vec3 direction) {
        Vector3d turned = GhastFrame.rotation(ghast).transform(new Vector3d(direction.x, direction.y, direction.z));
        return new Vec3(turned.x, turned.y, turned.z);
    }

    /**
     * Converts a box in this cell to the smallest upright box around it in the world.
     *
     * @param box the box
     * @return the box in the world
     */
    public AABB toWorld(AABB box) {
        Vec3 centre = box.getCenter();
        Vec3 world = toWorld(centre.x, centre.y, centre.z);
        Vec3 x = directionToWorld(new Vec3(box.getXsize() / 2.0, 0.0, 0.0));
        Vec3 y = directionToWorld(new Vec3(0.0, box.getYsize() / 2.0, 0.0));
        Vec3 z = directionToWorld(new Vec3(0.0, 0.0, box.getZsize() / 2.0));
        double halfX = Math.abs(x.x) + Math.abs(y.x) + Math.abs(z.x);
        double halfY = Math.abs(x.y) + Math.abs(y.y) + Math.abs(z.y);
        double halfZ = Math.abs(x.z) + Math.abs(y.z) + Math.abs(z.z);
        return new AABB(world.x - halfX, world.y - halfY, world.z - halfZ, world.x + halfX, world.y + halfY,
                world.z + halfZ);
    }

    /**
     * Moves a box from a cell to the world, and leaves any other box alone.
     *
     * @param level the level
     * @param box a box
     * @return the box to search instead
     */
    public static AABB relocate(Level level, AABB box) {
        if (!inCells(box.minY)) {
            return box;
        }
        Vec3 centre = box.getCenter();
        DeckCell cell = at(level, centre.x, centre.y, centre.z);
        return cell != null ? cell.toWorld(box) : box;
    }
}
