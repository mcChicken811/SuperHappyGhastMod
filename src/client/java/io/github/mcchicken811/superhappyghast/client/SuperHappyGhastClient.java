package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.SuperHappyGhastEntities;
import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import io.github.mcchicken811.superhappyghast.charge.ChargeMeter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Client-only entry point loaded after {@link SuperHappyGhast}.
 * Fabric skips this class on a dedicated server.
 */
public final class SuperHappyGhastClient implements ClientModInitializer {
    // Client thread only. Shared by every Happy Ghast the player pilots.
    private static final ChargeMeter SHOT_CHARGE = new ChargeMeter();

    /** Creates the client entry point for Fabric Loader. */
    public SuperHappyGhastClient() {}

    /**
     * Returns the pilot's shot charge while the player can fire, for display.
     *
     * @param client the game client
     * @return the charge, or null when the player is not piloting a Happy Ghast on a supporting server
     */
    public static @Nullable ChargeIndicator pilotCharge(Minecraft client) {
        return canFire(client) ? SHOT_CHARGE : null;
    }

    /**
     * Registers the projectile renderers, the rebindable shoot action with its charge bar, the descend, leave and
     * shield keys, flee mode with its cursor and stamina bar, the ghast's faces and form textures, and its armour,
     * shields and deck fixtures.
     */
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, SuperHappyGhastEntities.CHARGED_FIREBALL,
                ChargedFireballRenderer::new);
        // Vanilla's large fireball item is drawn 1.5 blocks wide, and its dragon fireball 2 blocks wide.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, SuperHappyGhastEntities.SOUL_FIREBALL,
                context -> new BillboardProjectileRenderer<>(context, GhastFormTextures.SOUL_FIREBALL, 1.5F,
                        BillboardProjectileRenderer.SOUL_FIRE));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
                SuperHappyGhastEntities.CHARGED_DRAGON_FIREBALL, context -> new BillboardProjectileRenderer<>(context,
                        Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon_fireball.png"), 2.0F));
        KeyMapping shoot = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.superhappyghast.shoot_fireball", InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY),
                KeyMappingContext.IN_GAME);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // A press and release within one tick leaves only a queued click. Count it as held for this tick,
            // so the meter releases an empty charge on the next tick instead of missing the tap.
            boolean pressed = false;
            while (shoot.consumeClick()) {
                pressed = true;
            }
            if (canFire(client) && client.gui.screen() == null && !client.isPaused()) {
                SHOT_CHARGE.tick(shoot.isDown() || pressed)
                        .ifPresent(charge -> ClientPlayNetworking.send(ShootFireballPayload.ofCharge(charge)));
            } else {
                // Opening a screen or leaving the seat drops the charge instead of firing it.
                SHOT_CHARGE.cancel();
                SHOT_CHARGE.tick(false);
            }
        });
        RiderControls.register();
        FleeControls.register();
        FleeCrosshair.register();
        ChargeBarHud.register(() -> {
            // Stamina takes the shot charge's place while fleeing, except during a shot the rules allow.
            ChargeIndicator charge = pilotCharge(Minecraft.getInstance());
            ChargeIndicator stamina = FleeControls.staminaShown(Minecraft.getInstance());
            return stamina == null || (charge != null && charge.active()) ? charge : stamina;
        });
        HappyGhastShootingFace.register();
        GhastFormTextures.register();
        GhastArmorClient.register();
        GhastShieldsClient.register();
        GhastDeckClient.register();
        SuperHappyGhast.LOGGER.info("Super Happy Ghast client initialized");
    }

    private static boolean canFire(Minecraft client) {
        var player = client.player;
        // A ghast holding its shields up can't shoot, as a player can't attack while blocking. A fleeing one can
        // only if the server allows it.
        return player != null && ShootFireballPayload.frontSeatMount(player) != null
                && ClientPlayNetworking.canSend(ShootFireballPayload.TYPE) && !RiderControls.holdsShields(client)
                && !FleeControls.blocksShooting();
    }
}
