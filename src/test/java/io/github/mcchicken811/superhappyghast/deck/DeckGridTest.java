package io.github.mcchicken811.superhappyghast.deck;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckGridTest {
    private static BlockPos old(String name) {
        return DeckKeys.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(name)).getOrThrow();
    }

    @Test
    void theBodyIsFourCellsEachWayBelowTheFirstLayer() {
        int body = 0;
        for (BlockPos cell : BlockPos.betweenClosed(-60, -60, -60, 60, 60, 60)) {
            if (DeckGrid.isBody(cell)) {
                body++;
                assertFalse(DeckGrid.canHold(cell));
            }
        }
        assertEquals(64, body);
        assertTrue(DeckGrid.canHold(new BlockPos(-2, 0, 1)), "The first layer stands on the body");
        assertTrue(DeckGrid.canHold(new BlockPos(2, -1, 0)), "Blocks can hang beside the body");
        assertTrue(DeckGrid.canHold(new BlockPos(0, DeckGrid.LIMIT - 1, 0)), "A tower can use every block");
        assertFalse(DeckGrid.canHold(new BlockPos(0, DeckGrid.LIMIT, 0)));
    }

    @Test
    void theTopAndTheHarnessedSidesButNotTheFrontTakeBlocks() {
        int faces = 0;
        for (BlockPos cell : DeckGrid.BODY_CELLS) {
            for (Direction face : Direction.values()) {
                if (DeckGrid.canBuildAgainst(cell, face)) {
                    faces++;
                    assertTrue(DeckGrid.canHold(cell.relative(face)), cell + " " + face);
                }
            }
        }
        assertEquals(16 + 3 * 4 * DeckGrid.HARNESS_DEPTH, faces, "The top, and two rows on the left, right and back");
        assertTrue(DeckGrid.canBuildAgainst(new BlockPos(1, -1, 0), Direction.EAST), "Left");
        assertTrue(DeckGrid.canBuildAgainst(new BlockPos(-2, -2, 0), Direction.WEST), "Right, lower row");
        assertTrue(DeckGrid.canBuildAgainst(new BlockPos(0, -2, -2), Direction.NORTH), "Back");
        assertFalse(DeckGrid.canBuildAgainst(new BlockPos(0, -1, 1), DeckGrid.FRONT), "Front");
        assertFalse(DeckGrid.canBuildAgainst(new BlockPos(1, -3, 0), Direction.EAST), "Below the harness");
        assertFalse(DeckGrid.canBuildAgainst(new BlockPos(0, -4, 0), Direction.DOWN), "Underside");
        assertFalse(DeckGrid.canBuildAgainst(new BlockPos(0, -1, 0), Direction.EAST), "Inside the body");
        assertFalse(DeckGrid.canBuildAgainst(new BlockPos(2, -1, 0), Direction.EAST), "Outside the body");
    }

    @Test
    void everySeatNeedsItsTwoSquaresAndThoseAbove() {
        Set<BlockPos> all = new HashSet<>();
        for (int seat = 0; seat < SeatChoice.SEATS; seat++) {
            List<BlockPos> cells = DeckGrid.seatCells(seat);
            all.addAll(cells);
            assertEquals(2, cells.stream().filter(cell -> cell.getY() == 0).count());
            assertEquals(2, cells.stream().filter(cell -> cell.getY() == 1).count());
            for (BlockPos cell : cells) {
                // The seat's side is the one its squares' centres are furthest toward.
                assertEquals(seat, SeatChoice.seatFor(cell.getX() + 0.5, cell.getZ() + 0.5), seat + " " + cell);
            }
        }
        assertEquals(16, all.size(), "No two seats share a square");
    }

    @Test
    void cellsAreSavedAsCoordinatesAndOldNamesStillLoad() {
        assertEquals(new BlockPos(1, 0, -2), old("1,0,-2"));
        assertEquals("1,0,-2", DeckKeys.CODEC.encodeStart(JsonOps.INSTANCE, new BlockPos(1, 0, -2)).getOrThrow()
                .getAsString());
        assertEquals("GAP_LEFT_BACK", DeckKeys.CODEC.encodeStart(JsonOps.INSTANCE, old("GAP_LEFT_BACK")).getOrThrow()
                .getAsString(), "A ghast that is saved again before it ticks keeps its old names");
        assertTrue(DeckKeys.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("SOMEWHERE")).isError());
    }

    @Test
    void oldSpotsMoveToTheNearestFreeSquares() {
        Map<BlockPos, BlockPos> moves = DeckKeys.settle(List.of(old("GAP_LEFT_FRONT"), old("LEFT"), old("FRONT_LEFT"),
                old("GAP_FRONT_LEFT"), old("BACK")));
        assertEquals(new BlockPos(1, 0, 1), moves.get(old("FRONT_LEFT")), "Corners stay where they were");
        assertEquals(new BlockPos(1, 0, 0), moves.get(old("LEFT")), "Edge middles move half a block forward or left");
        assertEquals(new BlockPos(0, 0, -2), moves.get(old("BACK")));
        assertEquals(new BlockPos(1, 0, -1), moves.get(old("GAP_LEFT_FRONT")), "The gap's nearest squares are taken");
        assertFalse(DeckGrid.seatCells(SeatChoice.FRONT).contains(moves.get(old("GAP_FRONT_LEFT"))),
                "A lantern beside the pilot should not take the seat");

        List<BlockPos> all = new ArrayList<>();
        for (String name : List.of("FRONT_LEFT", "LEFT", "BACK_LEFT", "BACK", "BACK_RIGHT", "RIGHT", "FRONT_RIGHT",
                "GAP_FRONT_LEFT", "GAP_LEFT_FRONT", "GAP_LEFT_BACK", "GAP_BACK_LEFT", "GAP_BACK_RIGHT",
                "GAP_RIGHT_BACK", "GAP_RIGHT_FRONT", "GAP_FRONT_RIGHT")) {
            all.add(old(name));
        }
        Map<BlockPos, BlockPos> full = DeckKeys.settle(all);
        assertEquals(15, new HashSet<>(full.values()).size(), "Every old spot gets its own square");
        assertTrue(full.values().stream().allMatch(DeckGrid::canHold));
    }
}
