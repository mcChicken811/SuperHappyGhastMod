package io.github.mcchicken811.superhappyghast.inertia;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What blocks weigh, from data packs in the format of Valkyrien Skies 2: {@code data/<namespace>/vs_mass/*.json}. Many mods
 * bring such files for their blocks, so a block weighs the same here as on its ships.
 *
 * <p>Each file has an entry or a list of them, with a {@code block} or {@code tag}, its {@code mass} in kilograms and
 * maybe a {@code priority}. The highest priority counts. At the same priority, an entry for the block itself beats one for
 * a tag. Only the server reads them.
 */
public final class BlockMasses {
    /** What a block weighs that no data pack mentions, as in Valkyrien Skies. */
    public static final double DEFAULT = 1000.0;

    private static final String FOLDER = "vs_mass";
    private static final Identifier ID = Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, FOLDER);

    // Server thread only.
    private static List<Entry> entries = List.of();
    private static final Map<Block, Double> KNOWN = new HashMap<>();
    private static int version;

    private BlockMasses() {}

    static void register() {
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(ID, new SimpleReloadListener<List<Entry>>() {
            @Override
            protected List<Entry> prepare(SharedState state) {
                return read(state.resourceManager());
            }

            @Override
            protected void apply(List<Entry> prepared, SharedState state) {
                entries = prepared;
                forget();
            }
        });
        // Tags can change without the files, and are there only after them.
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (!client) {
                forget();
            }
        });
    }

    private static void forget() {
        KNOWN.clear();
        version++;
    }

    /**
     * Returns a number that changes whenever masses may have changed.
     *
     * @return the version
     */
    public static int version() {
        return version;
    }

    /**
     * Returns what a block weighs.
     *
     * @param state the block
     * @return its mass in kilograms, 0 for air
     */
    public static double of(BlockState state) {
        if (state.isAir()) {
            return 0.0;
        }
        double mass = KNOWN.computeIfAbsent(state.getBlock(), block -> find(entries, state));
        // Two slabs in one. Data packs can only say what one weighs.
        return state.getValueOrElse(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM) == SlabType.DOUBLE ? 2.0 * mass : mass;
    }

    static double find(List<Entry> entries, BlockState state) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        Entry best = null;
        for (Entry entry : entries) {
            if ((entry.tag != null ? state.is(entry.tag) : id.equals(entry.block)) && (best == null
                    || entry.priority > best.priority || entry.priority == best.priority && best.tag != null
                    && entry.tag == null)) {
                best = entry;
            }
        }
        return best != null ? best.mass : DEFAULT;
    }

    private static List<Entry> read(ResourceManager manager) {
        List<Entry> found = new ArrayList<>();
        for (Map.Entry<Identifier, Resource> file : manager.listResources(FOLDER, path -> path.getPath().endsWith(".json"))
                .entrySet()) {
            try (Reader reader = file.getValue().openAsReader()) {
                found.addAll(parse(file.getKey().getNamespace(), JsonParser.parseReader(reader)));
            } catch (IOException | JsonParseException | IllegalStateException | UnsupportedOperationException
                    | NumberFormatException e) {
                SuperHappyGhast.LOGGER.error("Could not read the block masses in {}: {}", file.getKey(), e.getMessage());
            }
        }
        return found;
    }

    /**
     * Reads one file.
     *
     * @param namespace the namespace it is in, which decides the priority of entries without one
     * @param json the file
     * @return its entries
     * @throws JsonParseException if an entry has no block, tag or usable mass
     */
    static List<Entry> parse(String namespace, JsonElement json) {
        List<Entry> found = new ArrayList<>();
        for (JsonElement element : json.isJsonArray() ? json.getAsJsonArray() : List.of(json)) {
            JsonObject entry = element.getAsJsonObject();
            Identifier block = id(entry, "block");
            Identifier tag = id(entry, "tag");
            double mass = entry.has("mass") ? entry.get("mass").getAsDouble() : Double.NaN;
            if (block == null && tag == null || !(mass >= 0.0 && mass < Double.POSITIVE_INFINITY)) {
                throw new JsonParseException("An entry needs a block or tag, and a mass: " + entry);
            }
            found.add(new Entry(tag == null ? block : null, tag == null ? null : TagKey.create(Registries.BLOCK, tag), mass,
                    entry.has("priority") ? entry.get("priority").getAsInt() : usualPriority(namespace)));
        }
        return found;
    }

    // As Valkyrien Skies has it.
    private static int usualPriority(String namespace) {
        return switch (namespace) {
            case "valkyrienskies" -> 50;
            case "custom" -> 1000;
            default -> 100;
        };
    }

    private static @Nullable Identifier id(JsonObject entry, String key) {
        if (!entry.has(key)) {
            return null;
        }
        Identifier id = Identifier.tryParse(entry.get(key).getAsString());
        if (id == null) {
            throw new JsonParseException("Not a name: " + entry.get(key));
        }
        return id;
    }

    /**
     * What a file says about a block or a tag.
     *
     * @param block the block's name, or null for a tag
     * @param tag the tag, or null for a block
     * @param mass in kilograms
     * @param priority which entry counts
     */
    record Entry(@Nullable Identifier block, @Nullable TagKey<Block> tag, double mass, int priority) {}
}
