package io.github.mcchicken811.superhappyghast.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flee.FleeRules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The options in {@code config/superhappyghast.json}. They are game rules, so the server's file applies to everyone
 * on it. In single player that is the player's own file.
 *
 * @param flee the flee mode options
 */
public record ModConfig(FleeRules flee) {
    /** Used for a missing or unreadable file. */
    public static final ModConfig DEFAULT = new ModConfig(FleeRules.DEFAULT);

    /** The file's name in the config folder. */
    public static final String FILE_NAME = SuperHappyGhast.MOD_ID + ".json";

    private static final Codec<ModConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigOption.of(FleeRules.CODEC, "flee", FleeRules.DEFAULT).forGetter(ModConfig::flee))
            .apply(instance, ModConfig::new));
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Reads the config, and writes a file with the defaults if there is none. Options left out of the file keep their
     * defaults. A file with a mistake is left alone for its owner to fix, and the defaults apply meanwhile.
     *
     * @param file the config file
     * @return the options
     */
    public static ModConfig load(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.toAbsolutePath().getParent());
                Files.writeString(file, GSON.toJson(CODEC.encodeStart(JsonOps.INSTANCE, DEFAULT).getOrThrow()) + "\n");
                return DEFAULT;
            }
            return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
                    .getOrThrow(JsonParseException::new);
        } catch (IOException | JsonParseException e) {
            SuperHappyGhast.LOGGER.error("Could not read {}, so the default options apply: {}", file, e.getMessage());
            return DEFAULT;
        }
    }
}
