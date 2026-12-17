package io.github.mcchicken811.superhappyghast.deck;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

import java.util.Map;

/**
 * The light that a ghast's blocks give off, spread from cell to cell as vanilla spreads block light in the world: it
 * loses at least one level with each step, and solid blocks and the ghast's body stop it.
 *
 * <p>Vanilla's own light engine works on chunks, which a region doesn't have, so only the spreading is done here. How
 * much light a block lets through is vanilla's.
 */
final class DeckLight {
    /** No light at all. */
    static final DeckLight NONE = new DeckLight(Map.of());

    private static final int OPAQUE = 15;
    private static final BlockState BODY = Blocks.DIRT.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Map<BlockPos, BlockState> states;
    private final Long2IntMap levels = new Long2IntOpenHashMap();
    private final int body;

    private DeckLight(Map<BlockPos, BlockState> states) {
        this.states = states;
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        states.forEach((cell, state) -> {
            if (state.getLightEmission() > 0) {
                levels.put(cell.asLong(), state.getLightEmission());
                queue.enqueue(cell.asLong());
            }
        });
        while (!queue.isEmpty()) {
            spread(BlockPos.of(queue.dequeueLong()), queue);
        }
        this.body = levels.isEmpty() ? 0 : averageAroundBody();
    }

    /**
     * Works out the light of some blocks.
     *
     * @param states every block on the ghast by its cell, which must not change afterwards
     * @return their light
     */
    static DeckLight of(Map<BlockPos, BlockState> states) {
        return states.values().stream().anyMatch(state -> state.getLightEmission() > 0) ? new DeckLight(states) : NONE;
    }

    // Follows BlockLightEngine.propagateIncrease.
    private void spread(BlockPos from, LongArrayFIFOQueue queue) {
        int level = levels.get(from.asLong());
        if (level <= 1) {
            return;
        }
        BlockState state = state(from);
        for (Direction direction : Direction.values()) {
            BlockPos to = from.relative(direction);
            if (level - 1 <= levels.get(to.asLong())) {
                continue;
            }
            BlockState next = state(to);
            int left = level - LightEngine.getLightDampeningInto(state, next, direction,
                    Math.max(1, next.getLightDampening()));
            if (left > levels.get(to.asLong())) {
                levels.put(to.asLong(), left);
                queue.enqueue(to.asLong());
            }
        }
    }

    private BlockState state(BlockPos cell) {
        return DeckGrid.isBody(cell) ? BODY : states.getOrDefault(cell, AIR);
    }

    /**
     * Returns the light in a cell.
     *
     * @param cell the cell
     * @return a light level from 0 to 15
     */
    int at(BlockPos cell) {
        return levels.get(cell.asLong());
    }

    /**
     * Returns the light on the ghast's body, which is drawn with one level all over: the average over its skin, without
     * what solid blocks cover.
     *
     * @return a light level from 0 to 15
     */
    int onBody() {
        return body;
    }

    private int averageAroundBody() {
        int sum = 0;
        int count = 0;
        for (BlockPos cell : DeckGrid.BODY_CELLS) {
            for (Direction direction : Direction.values()) {
                BlockPos outside = cell.relative(direction);
                if (!DeckGrid.isBody(outside) && !isOpaque(state(outside))) {
                    sum += at(outside);
                    count++;
                }
            }
        }
        return count == 0 ? 0 : Math.round((float) sum / count);
    }

    /**
     * Returns whether no light gets into a block from outside, so that the light at its position is only its own.
     *
     * @param state the block
     * @return true for solid blocks
     */
    static boolean isOpaque(BlockState state) {
        return state.getLightDampening() >= OPAQUE;
    }
}
