package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.sleep.GhastSleep;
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

    /**
     * Registers the mod's projectiles, armour, shields, seats, deck blocks and their mass, fly mode, rocket boosts, ghast data,
     * networking, feeding and the mobs that attack ridden ghasts.
     */
    @Override
    public void onInitialize() {
        SuperHappyGhastEntities.register();
        GhastArmor.register();
        GhastAttachments.register();
        ShootFireballPayload.register();
        HappyGhastShotPayload.register();
        LeaveGhastPayload.register();
        GhastInertia.register();
        GhastFlight.register();
        GhastRockets.register();
        GhastShields.register();
        GhastSeats.register();
        // Feeding comes first, so a sneaking player can still feed blocks at the mouth.
        GhastFeeding.register();
        GhastSleep.register();
        GhastDeck.register();
        RiddenGhastTargetGoal.register();
        LOGGER.info("Better Happy Ghast Mod initialized");
    }
}
