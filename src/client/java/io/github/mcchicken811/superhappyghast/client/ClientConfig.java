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
import java.util.List;

/**
 * This player's own options, in {@code config/superhappyghast.json}. They change only how the player sees and aims, so
 * servers don't need them.
 */
public final class ClientConfig {
    /** The config file. */
    public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(SuperHappyGhast.MOD_ID + ".json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final Option AUTO_AIM = new Option("autoAim", false);
    private static final Option PILOT_THIRD_PERSON = new Option("pilotThirdPerson", true);
    private static final Option PILOT_CAMERA = new Option("pilotCamera", true);
    private static final Option CAMERA_MOTION = new Option("cameraMotion", true);
    private static final Option CURSOR_LINE = new Option("cursorLine", false);
    private static final List<Option> OPTIONS = List.of(AUTO_AIM, PILOT_THIRD_PERSON, PILOT_CAMERA, CAMERA_MOTION,
            CURSOR_LINE);

    private ClientConfig() {}

    /**
     * Returns whether fly mode locks the aim onto hostile mobs in the circle.
     *
     * @return true if the player turned it on
     */
    public static boolean autoAim() {
        return AUTO_AIM.value;
    }

    /**
     * Returns whether taking the pilot's seat switches to third person.
     *
     * @return false if the player turned it off
     */
    public static boolean pilotThirdPerson() {
        return PILOT_THIRD_PERSON.value;
    }

    /**
     * Returns whether the third-person camera stands further back and higher for the pilot.
     *
     * @return false if the player turned it off, which leaves vanilla's or another mod's camera alone
     */
    public static boolean pilotCamera() {
        return PILOT_CAMERA.value;
    }

    /**
     * Returns whether that camera trails the ghast, so the ghast moves and turns on screen.
     *
     * @return false if the player turned it off, for example because it makes them feel sick
     */
    public static boolean cameraMotion() {
        return CAMERA_MOTION.value;
    }

    /**
     * Returns whether a line joins fly mode's circle to the middle of the screen.
     *
     * @return true if the player turned it on
     */
    public static boolean cursorLine() {
        return CURSOR_LINE.value;
    }

    /**
     * Reads the file, adding any options it lacks so the player can find them. Anything else in the file stays. A file
     * with a mistake is left alone for the player to fix. Meanwhile the option with the mistake has its default, or every
     * option if the file can't be read at all.
     */
    static void load() {
        OPTIONS.forEach(option -> option.value = option.byDefault);
        try {
            JsonObject options = Files.exists(FILE)
                    ? JsonParser.parseString(Files.readString(FILE)).getAsJsonObject() : new JsonObject();
            boolean missing = false;
            boolean mistaken = false;
            for (Option option : OPTIONS) {
                JsonElement value = options.get(option.name);
                if (value == null) {
                    options.addProperty(option.name, option.byDefault);
                    missing = true;
                } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
                    option.value = value.getAsBoolean();
                } else {
                    mistaken = true;
                    SuperHappyGhast.LOGGER.error("In {}, {} must be true or false, not {}. It is {} until then.", FILE,
                            option.name, value, option.byDefault);
                }
            }
            if (missing && !mistaken) {
                Files.createDirectories(FILE.toAbsolutePath().getParent());
                Files.writeString(FILE, GSON.toJson(options) + "\n");
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            SuperHappyGhast.LOGGER.error("Could not use {}, so some options may have their defaults: {}", FILE,
                    e.getMessage());
        }
    }

    private static final class Option {
        final String name;
        final boolean byDefault;
        // Client thread only.
        boolean value;

        Option(String name, boolean byDefault) {
            this.name = name;
            this.byDefault = byDefault;
            value = byDefault;
        }
    }
}
