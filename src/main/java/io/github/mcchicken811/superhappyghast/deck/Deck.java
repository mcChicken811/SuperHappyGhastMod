package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * What stands on a ghast. Changes return a new value, so setting it on the ghast syncs it to clients.
 *
 * @param fixtures the block in each occupied {@link DeckGrid} cell
 */
public record Deck(Map<BlockPos, DeckFixture> fixtures) {
    /** Nothing placed. */
    public static final Deck EMPTY = new Deck(Map.of());

    /** Saved with the ghast. A block that no longer exists, such as a removed mod's, is left out. */
    public static final Codec<Deck> CODEC = Codec.unboundedMap(DeckKeys.CODEC, DeckFixture.CODEC)
            .promotePartial(error -> SuperHappyGhast.LOGGER.warn("Skipping a Happy Ghast's deck block: {}", error))
            .xmap(Deck::new, Deck::fixtures);

    /** Synced to every client that sees the ghast. */
    public static final StreamCodec<RegistryFriendlyByteBuf, Deck> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, BlockPos, DeckFixture, Map<BlockPos, DeckFixture>>map(
                    HashMap::new, BlockPos.STREAM_CODEC, DeckFixture.STREAM_CODEC).map(Deck::new, Deck::fixtures);

    /** Copies the map so the value never changes. */
    public Deck {
        fixtures = Map.copyOf(fixtures);
    }

    /**
     * Returns what stands in a cell.
     *
     * @param cell the cell
     * @return the block, or null if the cell is free
     */
    public @Nullable DeckFixture get(BlockPos cell) {
        return fixtures.get(cell);
    }
}
