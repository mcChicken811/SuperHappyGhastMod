package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What a click would place on a ghast's deck, for showing it beforehand.
 *
 * @param cell the cell of the spot it would go on
 * @param state the block as it would stand there
 */
public record DeckPreview(DeckCell cell, BlockState state) {
    /**
     * Returns the outline that shows where the block would go: the block's own, or for a small decoration the space it
     * stands in. A decoration stands back from the edge, so its own outline would be hidden from below, and the space
     * also tells a gap from a full spot.
     *
     * @param context who looks at it
     * @return the outline, from the block's lowest corner
     */
    public VoxelShape outline(CollisionContext context) {
        BlockPos anchor = cell.anchor();
        VoxelShape shape = state.getShape(cell.ghast().level(), anchor, context);
        return shape.isEmpty() || DeckRules.isDecoration(state) ? cell.spot().space()
                : shape.move(state.getOffset(anchor).scale(-1.0));
    }
}
