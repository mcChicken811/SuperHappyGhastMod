package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

/**
 * A kind of thing that can stand on a Happy Ghast's deck. Register each type in {@link DeckFixtureTypes}.
 *
 * <p>Players place a fixture by sneaking and using an item the type accepts on a free {@link DeckSpot}. They take it
 * back by sneaking and using an empty hand on it, which returns the item and drops any storage. The client draws
 * the placed item. A type adds behaviour through {@link #use}, and storage through {@link #storageSize}.
 */
public interface DeckFixtureType {
    /**
     * Returns the type's id, saved with each placed fixture.
     *
     * @return the id
     */
    Identifier id();

    /**
     * Returns whether an item places this type.
     *
     * @param stack the item in the player's hand
     * @return true if sneak-using it on the deck places this type
     */
    boolean accepts(ItemStack stack);

    /**
     * Returns how many item slots a placed fixture stores, saved with the ghast and dropped when it is removed.
     *
     * @return the slot count, 0 for none
     */
    default int storageSize() {
        return 0;
    }

    /**
     * Handles a player right-clicking a placed fixture without sneaking.
     *
     * @param player the player
     * @param ghast the ghast carrying it
     * @param spot where it stands
     * @param fixture the fixture
     */
    void use(ServerPlayer player, HappyGhast ghast, DeckSpot spot, DeckFixture fixture);

    /**
     * Returns the sounds of placing and removing a fixture.
     *
     * @param stack the placed item
     * @param level the level, which holds the data-driven block sounds
     * @return by default the item's block sounds, or none for other items
     */
    default BlockSoundSet sounds(ItemStack stack, LevelReader level) {
        return stack.getItem() instanceof BlockItem block
                ? block.getBlock().defaultBlockState().getSounds(level)
                : BlockSoundSet.EMPTY;
    }
}
