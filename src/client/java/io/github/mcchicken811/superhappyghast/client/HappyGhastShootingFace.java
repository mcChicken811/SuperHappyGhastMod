package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.mcchicken811.superhappyghast.HappyGhastShotPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

import java.io.IOException;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Shows a Happy Ghast's shooting face for a moment after it fires.
 *
 * <p>The face is the vanilla Ghast's shooting texture. Both ghasts share one body layout, but the Happy Ghast's
 * texture sheet is twice as tall, so the face texture is built at run time with the Ghast texture in its top half.
 * It follows resource packs and reloads with them.
 */
public final class HappyGhastShootingFace {
    /** How long the face shows, in ticks. A vanilla Ghast shows it for the same time while charging. */
    public static final int DURATION_TICKS = 10;

    /** Generated texture for an adult Happy Ghast that is shooting. */
    public static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "textures/entity/happy_ghast_shooting.png");

    /** Render state flag set while a ghast shows its shooting face. */
    public static final RenderStateDataKey<Boolean> SHOOTING =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":shooting");

    private static final Identifier GHAST_SHOOTING =
            Identifier.withDefaultNamespace("textures/entity/ghast/ghast_shooting.png");

    // Client thread only. Maps a ghast to the tick count at which its face returns to normal.
    private static final Map<HappyGhast, Integer> SHOOTING_UNTIL = new WeakHashMap<>();

    private HappyGhastShootingFace() {}

    static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                client.getTextureManager().registerProvider(TEXTURE, new Provider()));
        ClientPlayNetworking.registerGlobalReceiver(HappyGhastShotPayload.TYPE, (payload, context) -> {
            var level = context.client().level;
            if (level != null && level.getEntity(payload.ghastId()) instanceof HappyGhast ghast) {
                SHOOTING_UNTIL.put(ghast, ghast.tickCount + DURATION_TICKS);
            }
        });
    }

    /**
     * Checks whether the ghast fired recently enough to show its shooting face.
     *
     * @param ghast a ghast in the client level
     * @return true while the face should show
     */
    public static boolean isShooting(HappyGhast ghast) {
        Integer until = SHOOTING_UNTIL.get(ghast);
        return until != null && ghast.tickCount < until;
    }

    /**
     * Builds a Happy Ghast sheet with the Ghast's shooting face from the current resources.
     *
     * @param resourceManager the client's resources
     * @return the sheet and the Ghast texture's metadata. The caller closes it.
     * @throws IOException if the Ghast texture cannot be read
     */
    static TextureContents shootingSheet(ResourceManager resourceManager) throws IOException {
        try (TextureContents ghast = TextureContents.load(resourceManager, GHAST_SHOOTING)) {
            NativeImage source = ghast.image();
            int width = source.getWidth();
            // The Happy Ghast's UV space is square. Its body uses the top half, as the Ghast's does.
            NativeImage sheet = new NativeImage(source.format(), width, width, true);
            source.copyRect(sheet, 0, 0, 0, 0, width, Math.min(source.getHeight(), width), false, false);
            return new TextureContents(sheet, ghast.metadata());
        }
    }

    private static final class Provider extends TextureProvider2d {
        @Override
        public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
            return shootingSheet(resourceManager);
        }
    }
}
