package io.github.mcchicken811.superhappyghast.client;

/** Implemented by every particle through a mixin, to show those of blocks on Happy Ghasts. */
public interface DeckParticle {
    /** Moves the particle to its ghast if it is in a ghast's region, far above the world. */
    void superhappyghast$moveToGhast();
}
