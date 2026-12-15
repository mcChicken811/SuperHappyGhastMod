package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The contents of the deck's block entities, such as a furnace's items and progress. Saved with the ghast and never
 * synced, because players see contents through menus.
 *
 * <p>Block entities change without telling anyone, so this reads them at the moment the ghast is saved.
 */
public final class DeckData {
    /** Saved with the ghast. */
    public static final Codec<DeckData> CODEC =
            Codec.unboundedMap(DeckSpot.CODEC, CompoundTag.CODEC).xmap(DeckData::new, DeckData::current);

    private final Map<DeckSpot, CompoundTag> loaded = new EnumMap<>(DeckSpot.class);
    private @Nullable DeckBlocks live;

    /** Creates data for a ghast with nothing saved. */
    public DeckData() {}

    private DeckData(Map<DeckSpot, CompoundTag> saved) {
        loaded.putAll(saved);
    }

    /** Makes these blocks the ones to save. */
    void attach(DeckBlocks blocks) {
        live = blocks;
    }

    /** Takes the saved contents of a block that is being set up again, or null if it has none. */
    @Nullable CompoundTag take(DeckSpot spot) {
        return loaded.remove(spot);
    }

    private Map<DeckSpot, CompoundTag> current() {
        Map<DeckSpot, CompoundTag> current = new EnumMap<>(loaded);
        if (live != null) {
            live.save(current);
        }
        return current;
    }
}
