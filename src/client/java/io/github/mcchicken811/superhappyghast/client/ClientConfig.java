package io.github.mcchicken811.superhappyghast.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * This player's own options, in {@code config/superhappyghast.json}. They change only how the player aims, so servers
 * don't need them.
 */
public final class ClientConfig {
    /** The config file. */
    public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(SuperHappyGhast.MOD_ID + ".json");

    private static final String AUTO_AIM = "autoAim";
    private static final boolean AUTO_AIM_DEFAULT = false;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // Client thread only.
    private static boolean autoAim = AUTO_AIM_DEFAULT;

    private ClientConfig() {}

    /**
     * Returns whether fly mode locks the aim onto hostile mobs in the circle.
     *
     * @return true if the player turned it on
     */
    public static boolean autoAim() {
        return autoAim;
    }

    /**
     * Reads the file, adding any option it lacks so the player can find it. Anything else in the file stays. A file with
     * a mistake is left alone for the player to fix, and the defaults apply meanwhile.
     */
    static void load() {
        autoAim = AUTO_AIM_DEFAULT;
        try {
            JsonObject options = Files.exists(FILE)
                    ? JsonParser.parseString(Files.readString(FILE)).getAsJsonObject() : new JsonObject();
            JsonElement value = options.get(AUTO_AIM);
            if (value == null) {
                options.addProperty(AUTO_AIM, AUTO_AIM_DEFAULT);
                Files.createDirectories(FILE.toAbsolutePath().getParent());
                Files.writeString(FILE, GSON.toJson(options) + "\n");
            } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
                autoAim = value.getAsBoolean();
            } else {
                throw new JsonParseException(AUTO_AIM + " must be true or false, not " + value);
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            SuperHappyGhast.LOGGER.error("Could not use {}, so the default options apply: {}", FILE, e.getMessage());
        }
    }
}
