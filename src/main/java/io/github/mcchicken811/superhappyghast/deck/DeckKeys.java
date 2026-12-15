package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Names the deck's cells in saves, and finds cells for blocks saved before the deck was a grid.
 *
 * <p>A cell is saved as its coordinates, such as {@code "1,0,-2"}. Earlier saves name one of fifteen spots, such as
 * {@code "FRONT_LEFT"}. Those load as placeholder cells that nothing else can use, until {@link #settle} gives every
 * block a real one.
 */
final class DeckKeys {
    /** Saves a cell, and reads both kinds of name. */
    static final Codec<BlockPos> CODEC = Codec.STRING.comapFlatMap(DeckKeys::read, DeckKeys::write);

    private static final int PLACEHOLDER_Y = -1000;

    // In the order they were declared: the seven spots for any block, then the gaps for small decorations.
    private enum OldSpot {
        FRONT_LEFT(1.5, 1.5), LEFT(1.5, 0.0), BACK_LEFT(1.5, -1.5), BACK(0.0, -1.5), BACK_RIGHT(-1.5, -1.5),
        RIGHT(-1.5, 0.0), FRONT_RIGHT(-1.5, 1.5), GAP_FRONT_LEFT(0.75, 1.5), GAP_LEFT_FRONT(1.5, 0.75),
        GAP_LEFT_BACK(1.5, -0.75), GAP_BACK_LEFT(0.75, -1.5), GAP_BACK_RIGHT(-0.75, -1.5),
        GAP_RIGHT_BACK(-1.5, -0.75), GAP_RIGHT_FRONT(-1.5, 0.75), GAP_FRONT_RIGHT(-0.75, 1.5);

        private final double left;
        private final double forward;

        OldSpot(double left, double forward) {
            this.left = left;
            this.forward = forward;
        }

        private double distanceTo(BlockPos square) {
            return Math.hypot(square.getX() + 0.5 - left, square.getZ() + 0.5 - forward);
        }
    }

    private DeckKeys() {}

    private static DataResult<BlockPos> read(String key) {
        String[] parts = key.split(",");
        try {
            return parts.length == 3 ? DataResult.success(new BlockPos(Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[2])))
                    : DataResult.success(new BlockPos(OldSpot.valueOf(key).ordinal(), PLACEHOLDER_Y, 0));
        } catch (IllegalArgumentException e) {
            return DataResult.error(() -> "Not a place on a Happy Ghast: " + key);
        }
    }

    private static String write(BlockPos cell) {
        return cell.getY() == PLACEHOLDER_Y ? OldSpot.values()[cell.getX()].name()
                : cell.getX() + "," + cell.getY() + "," + cell.getZ();
    }

    /**
     * Finds a cell for each block that has only an old spot: the nearest free square of the top. The seven large spots
     * choose first, then the gaps, each in their old order. The pilot's two squares come last, so that a lantern that
     * stood beside the pilot doesn't take their seat.
     *
     * @param cells every cell with something in it
     * @return the new cell of each placeholder
     */
    static Map<BlockPos, BlockPos> settle(Collection<BlockPos> cells) {
        List<BlockPos> waiting = cells.stream().filter(cell -> cell.getY() == PLACEHOLDER_Y)
                .sorted(Comparator.comparingInt(BlockPos::getX)).toList();
        if (waiting.isEmpty()) {
            return Map.of();
        }
        List<BlockPos> squares = new ArrayList<>();
        // Of two squares as near, the one further forward and then further left comes first.
        for (int z = DeckGrid.MAX; z >= DeckGrid.MIN; z--) {
            for (int x = DeckGrid.MAX; x >= DeckGrid.MIN; x--) {
                squares.add(new BlockPos(x, 0, z));
            }
        }
        Set<BlockPos> pilot = new HashSet<>(DeckGrid.seatCells(0));
        Set<BlockPos> taken = new HashSet<>(cells);
        Map<BlockPos, BlockPos> moves = new HashMap<>();
        for (BlockPos placeholder : waiting) {
            OldSpot spot = OldSpot.values()[placeholder.getX()];
            // Sixteen squares always hold the fifteen old spots.
            squares.stream().filter(square -> !taken.contains(square))
                    .min(Comparator.<BlockPos, Boolean>comparing(pilot::contains)
                            .thenComparingDouble(spot::distanceTo))
                    .ifPresent(square -> {
                        taken.add(square);
                        moves.put(placeholder, square);
                    });
        }
        return moves;
    }
}
