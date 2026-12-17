package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * The grid of cells that blocks fill on a harnessed Happy Ghast.
 *
 * <p>A cell is a {@link BlockPos} in the ghast's frame: +x is its left, +y is up and +z is out of its face. The first
 * layer, y = 0, stands on the 4x4 top, where x and z run from {@link #MIN} to {@link #MAX}. The ghast's own body fills
 * the 4x4x4 cells below that. Every other cell within {@link #REACH} of the body can hold a block.
 */
public final class DeckGrid {
    /** Height of the harnessed top above the ghast's feet, where riders sit and the first layer stands. */
    public static final double TOP = 4.0;

    /** The lowest x and z over the top. */
    public static final int MIN = -2;

    /** The highest x and z over the top. */
    public static final int MAX = 1;

    /** The most blocks one ghast can carry. A door or a bed is two. */
    public static final int LIMIT = 50;

    /** How far from the body a block can be, in cells. As many as fit in a row, so only a build in pieces meets it. */
    public static final int REACH = LIMIT;

    private static final int BODY_HEIGHT = 4;

    /** Every cell inside the ghast's body. */
    static final List<BlockPos> BODY_CELLS = BlockPos.betweenClosedStream(MIN, -BODY_HEIGHT, MIN, MAX, -1, MAX)
            .map(BlockPos::immutable).toList();

    private DeckGrid() {}

    /**
     * Returns whether a cell is inside the ghast's body, which block code sees as solid ground.
     *
     * @param cell the cell
     * @return true for the 4x4x4 cells under the first layer
     */
    public static boolean isBody(BlockPos cell) {
        return cell.getX() >= MIN && cell.getX() <= MAX && cell.getZ() >= MIN && cell.getZ() <= MAX
                && cell.getY() < 0 && cell.getY() >= -BODY_HEIGHT;
    }

    /**
     * Returns whether a cell can hold a block.
     *
     * @param cell the cell
     * @return true if it is near enough to the ghast and outside its body
     */
    public static boolean canHold(BlockPos cell) {
        return cell.getX() >= MIN - REACH && cell.getX() <= MAX + REACH
                && cell.getZ() >= MIN - REACH && cell.getZ() <= MAX + REACH
                && cell.getY() >= -BODY_HEIGHT - REACH && cell.getY() < REACH && !isBody(cell);
    }

    /**
     * Returns the cells that a seat's rider needs free: the two squares that the seat straddles, and those above them.
     *
     * @param seat a seat from {@link SeatChoice}
     * @return the four cells
     */
    public static List<BlockPos> seatCells(int seat) {
        return switch (seat) {
            case SeatChoice.FRONT -> pair(-1, MAX, 0, MAX);
            case SeatChoice.BACK -> pair(-1, MIN, 0, MIN);
            case SeatChoice.LEFT -> pair(MAX, -1, MAX, 0);
            default -> pair(MIN, -1, MIN, 0);
        };
    }

    private static List<BlockPos> pair(int x1, int z1, int x2, int z2) {
        return List.of(new BlockPos(x1, 0, z1), new BlockPos(x2, 0, z2), new BlockPos(x1, 1, z1),
                new BlockPos(x2, 1, z2));
    }
}
