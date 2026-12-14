package io.github.mcchicken811.superhappyghast;

import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SuperHappyGhastTest {
    @Test
    void fabricDiscoversModAndItsDependencies() {
        FabricLoader loader = FabricLoader.getInstance();
        assertTrue(loader.isModLoaded(SuperHappyGhast.MOD_ID));
        assertTrue(loader.isModLoaded("minecraft"));
        assertTrue(loader.isModLoaded("fabric-api"));
    }
}
