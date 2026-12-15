package io.github.mcchicken811.superhappyghast.config;

import io.github.mcchicken811.superhappyghast.flee.FleeRules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModConfigTest {
    private static ModConfig parse(Path folder, String text) throws IOException {
        Path file = folder.resolve("test.json");
        Files.writeString(file, text);
        ModConfig config = ModConfig.load(file);
        assertEquals(text, Files.readString(file), "Loading must not change the file");
        return config;
    }

    @Test
    void writesTheDefaultsOnFirstUse(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config").resolve(ModConfig.FILE_NAME);
        ModConfig first = ModConfig.load(file);
        assertFalse(first.flee().allowShooting());
        assertEquals(1.0, first.flee().staminaDrainMultiplier());
        // The file lists every option, so players can see what there is to change.
        String text = Files.readString(file);
        assertTrue(text.contains("allowShooting") && text.contains("staminaDrainMultiplier"), text);
        assertEquals(first, ModConfig.load(file));
    }

    @Test
    void readsOptionsAndFillsInMissingOnes(@TempDir Path folder) throws IOException {
        assertEquals(new FleeRules(true, 0.0),
                parse(folder, "{\"flee\": {\"allowShooting\": true, \"staminaDrainMultiplier\": 0}}").flee());
        assertEquals(new FleeRules(false, 2.5), parse(folder, "{\"flee\": {\"staminaDrainMultiplier\": 2.5}}").flee());
        assertEquals(ModConfig.DEFAULT, parse(folder, "{}"));
    }

    @Test
    void mistakesFallBackToTheDefaults(@TempDir Path folder) throws IOException {
        assertEquals(ModConfig.DEFAULT, parse(folder, "{\"flee\": {\"allowShooting\": true, "));
        assertEquals(ModConfig.DEFAULT, parse(folder, ""));
        assertEquals(ModConfig.DEFAULT, parse(folder, "{\"flee\": {\"staminaDrainMultiplier\": -1}}"));
        assertEquals(ModConfig.DEFAULT, parse(folder, "{\"flee\": {\"allowShooting\": \"yes\"}}"));
    }
}
