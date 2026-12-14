package io.github.mcchicken811.superhappyghast;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared Fabric entry point for both the game client and the dedicated server. */
public final class SuperHappyGhast implements ModInitializer {
    /** Namespace used by the mod in {@code fabric.mod.json}. */
    public static final String MOD_ID = "superhappyghast";

    /** Logger shared by both entry points so their startup messages use the same tag. */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Creates the shared entry point for Fabric Loader. */
    public SuperHappyGhast() {}

    /** Registers the charged fireball, the pilot's fireball request and the shot notification. */
    @Override
    public void onInitialize() {
        SuperHappyGhastEntities.register();
        ShootFireballPayload.register();
        HappyGhastShotPayload.register();
        LOGGER.info("Super Happy Ghast initialized");
    }
}
