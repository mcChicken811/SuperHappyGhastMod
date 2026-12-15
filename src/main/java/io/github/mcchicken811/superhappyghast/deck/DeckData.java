package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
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
            Codec.unboundedMap(DeckKeys.CODEC, CompoundTag.CODEC).xmap(DeckData::new, DeckData::current);

    private final Map<BlockPos, CompoundTag> loaded = new HashMap<>();
    private @Nullable DeckBlocks live;

    /** Creates data for a ghast with nothing saved. */
    public DeckData() {}

    private DeckData(Map<BlockPos, CompoundTag> saved) {
        loaded.putAll(saved);
    }

    /** Makes these blocks the ones to save. */
    void attach(DeckBlocks blocks) {
        // A ghast that changes dimension is a new one, loaded from a save. Fabric then gives it the old one's
        // attachments themselves, so this one still belongs to the old ghast's blocks.
        DeckBlocks before = live;
        if (before != null && before != blocks) {
            loaded.clear();
            before.save(loaded);
        }
        live = blocks;
    }

    /** Takes the saved contents of a block that is being set up again, or null if it has none. */
    @Nullable CompoundTag take(BlockPos cell) {
        return loaded.remove(cell);
    }

    /** Follows blocks from old saves to their cells. */
    void move(Map<BlockPos, BlockPos> moves) {
        moves.forEach((from, to) -> {
            CompoundTag tag = loaded.remove(from);
            if (tag != null) {
                loaded.put(to, tag);
            }
        });
    }

    private Map<BlockPos, CompoundTag> current() {
        Map<BlockPos, CompoundTag> current = new HashMap<>(loaded);
        if (live != null) {
            live.save(current);
        }
        return current;
    }
}
