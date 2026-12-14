package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client-only entry point loaded after {@link SuperHappyGhast}.
 * Fabric skips this class on a dedicated server.
 */
public final class SuperHappyGhastClient implements ClientModInitializer {
    /** Creates the client entry point for Fabric Loader. */
    public SuperHappyGhastClient() {}

    /** Logs client startup using the shared mod logger. */
    @Override
    public void onInitializeClient() {
        SuperHappyGhast.LOGGER.info("Super Happy Ghast client initialized");
    }
}
