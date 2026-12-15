package io.github.mcchicken811.superhappyghast.deck;

/** Implemented by every Happy Ghast through a mixin, to hold this side's working deck blocks. */
public interface DeckCarrier {
    /**
     * Returns this side's blocks on the ghast's deck.
     *
     * @return the blocks
     */
    DeckBlocks superhappyghast$deckBlocks();
}
