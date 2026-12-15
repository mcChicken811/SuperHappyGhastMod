package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The items stored in each deck spot's fixture, such as a chest's contents. Saved with the ghast, never synced:
 * players see contents through the menu.
 *
 * @param slots the stored items for each spot whose fixture has storage
 */
public record DeckStorage(Map<DeckSpot, List<ItemStack>> slots) {
    /** Nothing stored. */
    public static final DeckStorage EMPTY = new DeckStorage(Map.of());

    private static final Codec<DeckSpot> SPOT_CODEC = Codec.STRING.xmap(DeckSpot::valueOf, DeckSpot::name);

    /** Saved with the ghast. */
    public static final Codec<DeckStorage> CODEC = Codec.unboundedMap(SPOT_CODEC,
            ItemStack.OPTIONAL_CODEC.listOf()).xmap(DeckStorage::new, DeckStorage::slots);

    /** Copies the map and lists so the value never changes. */
    public DeckStorage {
        Map<DeckSpot, List<ItemStack>> copy = new EnumMap<>(DeckSpot.class);
        slots.forEach((spot, items) -> copy.put(spot, List.copyOf(items)));
        slots = Collections.unmodifiableMap(copy);
    }

    /**
     * Returns a spot's stored items, padded with empty stacks.
     *
     * @param spot the spot
     * @param size the fixture's storage size
     * @return the items, exactly {@code size} long
     */
    public List<ItemStack> get(DeckSpot spot, int size) {
        List<ItemStack> stored = slots.getOrDefault(spot, List.of());
        List<ItemStack> padded = new ArrayList<>(Collections.nCopies(size, ItemStack.EMPTY));
        for (int i = 0; i < Math.min(size, stored.size()); i++) {
            padded.set(i, stored.get(i));
        }
        return padded;
    }

    /**
     * Returns this storage with a spot's items replaced.
     *
     * @param spot the spot
     * @param items the new items, or an empty list to clear the spot
     * @return the new storage
     */
    public DeckStorage with(DeckSpot spot, List<ItemStack> items) {
        Map<DeckSpot, List<ItemStack>> copy = new EnumMap<>(DeckSpot.class);
        copy.putAll(slots);
        if (items.stream().allMatch(ItemStack::isEmpty)) {
            copy.remove(spot);
        } else {
            copy.put(spot, items);
        }
        return new DeckStorage(copy);
    }
}
