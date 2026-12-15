package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.server.level.ServerLevel;

/**
 * Implemented by vanilla's lists of scheduled ticks through a mixin, so that ticks scheduled in a {@link DeckRegion}
 * reach the ghast. Vanilla keeps them by chunk, and a region has none.
 */
public interface DeckTicks {
    /**
     * Tells the list which level it is for.
     *
     * @param level the level
     */
    void superhappyghast$setLevel(ServerLevel level);
}
