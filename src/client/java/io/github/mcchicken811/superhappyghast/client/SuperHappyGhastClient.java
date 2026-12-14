package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.phys.HitResult;

/**
 * Client-only entry point loaded after {@link SuperHappyGhast}.
 * Fabric skips this class on a dedicated server.
 */
public final class SuperHappyGhastClient implements ClientModInitializer {
    private boolean shootHeld;

    /** Creates the client entry point for Fabric Loader. */
    public SuperHappyGhastClient() {}

    /** Registers a rebindable in-game action for the front seat. */
    @Override
    public void onInitializeClient() {
        KeyMapping shoot = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.superhappyghast.shoot_fireball", InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY),
                KeyMappingContext.IN_GAME);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Drain keyboard repeats and clicks made while riding in another seat.
            boolean wasHeld = shootHeld;
            shootHeld = shoot.isDown();
            while (shoot.consumeClick()) {
                if (wasHeld || client.gui.screen() != null || client.isPaused() || client.player == null
                        || ShootFireballPayload.frontSeatMount(client.player) == null
                        || !ClientPlayNetworking.canSend(ShootFireballPayload.TYPE)) {
                    continue;
                }
                wasHeld = true;
                HitResult hit = client.hitResult;
                ClientPlayNetworking.send(new ShootFireballPayload(hit != null && hit.getType() == HitResult.Type.BLOCK));
            }
        });
        SuperHappyGhast.LOGGER.info("Super Happy Ghast client initialized");
    }
}
