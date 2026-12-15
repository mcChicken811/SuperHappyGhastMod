package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The contents of deck chests saved before the deck carried working blocks. They move into the chests' own block
 * entities when the ghast loads, and then this stays empty.
 *
 * @param slots the stored items for each cell whose fixture has storage
 */
public record DeckStorage(Map<BlockPos, List<ItemStack>> slots) {
    /** Nothing stored. */
    public static final DeckStorage EMPTY = new DeckStorage(Map.of());

    /** Saved with the ghast. */
    public static final Codec<DeckStorage> CODEC = Codec.unboundedMap(DeckKeys.CODEC,
            ItemStack.OPTIONAL_CODEC.listOf()).xmap(DeckStorage::new, DeckStorage::slots);

    /** Copies the map and lists so the value never changes. */
    public DeckStorage {
        Map<BlockPos, List<ItemStack>> copy = new HashMap<>();
        slots.forEach((cell, items) -> copy.put(cell, List.copyOf(items)));
        slots = Collections.unmodifiableMap(copy);
    }

    /**
     * Returns a cell's stored items, padded with empty stacks.
     *
     * @param cell the cell
     * @param size the fixture's storage size
     * @return the items, exactly {@code size} long
     */
    public List<ItemStack> get(BlockPos cell, int size) {
        List<ItemStack> stored = slots.getOrDefault(cell, List.of());
        List<ItemStack> padded = new ArrayList<>(Collections.nCopies(size, ItemStack.EMPTY));
        for (int i = 0; i < Math.min(size, stored.size()); i++) {
            padded.set(i, stored.get(i));
        }
        return padded;
    }

    /**
     * Returns this storage with a cell's items replaced.
     *
     * @param cell the cell
     * @param items the new items, or an empty list to clear the cell
     * @return the new storage
     */
    public DeckStorage with(BlockPos cell, List<ItemStack> items) {
        Map<BlockPos, List<ItemStack>> copy = new HashMap<>();
        copy.putAll(slots);
        if (items.stream().allMatch(ItemStack::isEmpty)) {
            copy.remove(cell);
        } else {
            copy.put(cell, items);
        }
        return new DeckStorage(copy);
    }

    /** Returns this storage with blocks from old saves moved to their cells. */
    DeckStorage moved(Map<BlockPos, BlockPos> moves) {
        Map<BlockPos, List<ItemStack>> copy = new HashMap<>();
        slots.forEach((cell, items) -> copy.put(moves.getOrDefault(cell, cell), items));
        return new DeckStorage(copy);
    }
}
