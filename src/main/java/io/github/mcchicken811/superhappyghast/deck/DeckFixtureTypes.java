package io.github.mcchicken811.superhappyghast.deck;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every fixture type that can stand on a Happy Ghast's deck, by id. Add new types with {@link #register}.
 */
public final class DeckFixtureTypes {
    private static final Map<Identifier, DeckFixtureType> TYPES = new LinkedHashMap<>();

    /** Chests and trapped chests, which store 27 stacks. A trapped chest gives no redstone signal on a ghast. */
    public static final DeckFixtureType CHEST = register(new ChestFixtureType(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "chest"),
            stack -> stack.is(Items.CHEST) || stack.is(Items.TRAPPED_CHEST)));

    /** Ender chests, which open the player's own ender chest. */
    public static final DeckFixtureType ENDER_CHEST = register(new EnderChestFixtureType(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "ender_chest")));

    /** Saves a type by its id. */
    public static final Codec<DeckFixtureType> CODEC = Identifier.CODEC.comapFlatMap(
            id -> {
                DeckFixtureType type = TYPES.get(id);
                return type != null ? DataResult.success(type) : DataResult.error(() -> "Unknown deck fixture " + id);
            },
            DeckFixtureType::id);

    /** Syncs a type by its id. */
    public static final StreamCodec<ByteBuf, DeckFixtureType> STREAM_CODEC = Identifier.STREAM_CODEC.map(
            id -> {
                DeckFixtureType type = TYPES.get(id);
                if (type == null) {
                    throw new IllegalArgumentException("Unknown deck fixture " + id);
                }
                return type;
            },
            DeckFixtureType::id);

    private DeckFixtureTypes() {}

    /** Loads this class so the built-in types register during mod initialization. */
    public static void bootstrap() {}

    /**
     * Adds a fixture type. Call it during mod initialization, on both sides.
     *
     * @param type the type
     * @param <T> the type's class
     * @return the type
     */
    public static <T extends DeckFixtureType> T register(T type) {
        if (TYPES.putIfAbsent(type.id(), type) != null) {
            throw new IllegalArgumentException("Deck fixture " + type.id() + " is already registered");
        }
        return type;
    }

    /**
     * Returns the type an item places.
     *
     * @param stack the item
     * @return the first registered type that accepts it, or null
     */
    public static @Nullable DeckFixtureType forItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (DeckFixtureType type : TYPES.values()) {
            if (type.accepts(stack)) {
                return type;
            }
        }
        return null;
    }
}
