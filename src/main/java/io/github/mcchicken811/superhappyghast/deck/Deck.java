package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * What stands on each deck spot. Changes return a new value, so setting it on the ghast syncs it to clients.
 *
 * @param fixtures the fixture on each occupied spot
 */
public record Deck(Map<DeckSpot, DeckFixture> fixtures) {
    /** Nothing placed. */
    public static final Deck EMPTY = new Deck(Map.of());

    /** Saved with the ghast. A block that no longer exists, such as a removed mod's, is left out. */
    public static final Codec<Deck> CODEC = Codec.unboundedMap(DeckSpot.CODEC, DeckFixture.CODEC)
            .promotePartial(error -> SuperHappyGhast.LOGGER.warn("Skipping a Happy Ghast's deck block: {}", error))
            .xmap(Deck::new, Deck::fixtures);

    /** Synced to every client that sees the ghast. */
    public static final StreamCodec<RegistryFriendlyByteBuf, Deck> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, DeckSpot, DeckFixture, Map<DeckSpot, DeckFixture>>map(
                    HashMap::new, ByteBufCodecs.idMapper(i -> DeckSpot.values()[i], DeckSpot::ordinal),
                    DeckFixture.STREAM_CODEC).map(Deck::new, Deck::fixtures);

    /** Copies the map so the value never changes. */
    public Deck {
        fixtures = Map.copyOf(fixtures);
    }

    /**
     * Returns what stands on a spot.
     *
     * @param spot the spot
     * @return the fixture, or null if the spot is free
     */
    public @Nullable DeckFixture get(DeckSpot spot) {
        return fixtures.get(spot);
    }

    /**
     * Returns this deck with a spot changed.
     *
     * @param spot the spot
     * @param fixture the new fixture, or null to clear the spot
     * @return the new deck
     */
    public Deck with(DeckSpot spot, @Nullable DeckFixture fixture) {
        Map<DeckSpot, DeckFixture> copy = new EnumMap<>(DeckSpot.class);
        copy.putAll(fixtures);
        if (fixture == null) {
            copy.remove(spot);
        } else {
            copy.put(spot, fixture);
        }
        return new Deck(copy);
    }
}
