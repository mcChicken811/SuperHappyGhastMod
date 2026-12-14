package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.api.ClientModInitializer;

public final class SuperHappyGhastClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SuperHappyGhast.LOGGER.info("Super Happy Ghast client initialized");
    }
}
