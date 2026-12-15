package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.world.entity.animal.happyghast.HappyGhast;

import java.util.Set;

/** Implemented by every level through a mixin, to find the ghasts that carry blocks without searching for them. */
public interface DeckLevel {
    /**
     * Returns the ghasts in this level that carried a block when last looked at.
     *
     * @return the ghasts, which {@link DeckBlocks} keeps up to date
     */
    Set<HappyGhast> superhappyghast$ghastsWithBlocks();
}
