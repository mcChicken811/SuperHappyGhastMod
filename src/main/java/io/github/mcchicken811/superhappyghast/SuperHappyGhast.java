package io.github.mcchicken811.superhappyghast;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SuperHappyGhast implements ModInitializer {
    public static final String MOD_ID = "superhappyghast";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Super Happy Ghast initialized");
    }
}
