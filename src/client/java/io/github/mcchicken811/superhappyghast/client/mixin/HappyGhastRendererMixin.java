package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.client.GhastArmorClient;
import io.github.mcchicken811.superhappyghast.client.GhastDeckClient;
import io.github.mcchicken811.superhappyghast.client.GhastFormTextures;
import io.github.mcchicken811.superhappyghast.client.GhastRocketsClient;
import io.github.mcchicken811.superhappyghast.client.GhastShieldsClient;
import io.github.mcchicken811.superhappyghast.client.GhastSleepClient;
import io.github.mcchicken811.superhappyghast.client.HappyGhastShootingFace;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.form.GhastFeeding;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Draws an adult Happy Ghast in its form's texture, with the shooting and snoring faces, the transformation turn, its
 * armour, its shields, deck blocks and rockets.
 */
@Mixin(HappyGhastRenderer.class)
abstract class HappyGhastRendererMixin {
    @Unique
    private static final RenderStateDataKey<GhastForm> FORM =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":form");

    @Unique
    private static final RenderStateDataKey<Integer> SNORE_FRAME =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":snore_frame");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;"
            + "Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;F)V", at = @At("TAIL"))
    private void superhappyghast$extractForm(HappyGhast ghast, HappyGhastRenderState state, float partialTicks,
            CallbackInfo ci) {
        // Render states can be reused, so write every value every frame.
        state.setData(HappyGhastShootingFace.SHOOTING, HappyGhastShootingFace.isShooting(ghast));
        state.setData(FORM, GhastAttachments.form(ghast).form());
        state.setData(SNORE_FRAME, GhastSleepClient.snoreFrame(ghast));
        state.setData(GhastArmorClient.ARMOR, ghast.getItemBySlot(GhastArmor.SLOT).copy());
        GhastShieldsClient.extract(ghast, state, partialTicks);
        GhastDeckClient.extract(ghast, state, partialTicks);
        GhastRocketsClient.extract(ghast, state);
        // The transformation turns the body once. The server adds the same turn when it places the mouth.
        state.bodyRot += GhastFeeding.spinDegrees(ghast, partialTicks);
    }

    // A tilted body's corners reach past its upright hitbox, and builds reach past both.
    @Inject(method = "getBoundingBoxForCulling(Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;F)"
            + "Lnet/minecraft/world/phys/AABB;", at = @At("RETURN"), cancellable = true)
    private void superhappyghast$keepWholeGhastVisible(HappyGhast ghast, float partialTicks,
            CallbackInfoReturnable<AABB> cir) {
        AABB box = cir.getReturnValue();
        if (GhastFlight.attitude(ghast).active()) {
            box = box.inflate(ghast.getBbWidth() / 2.0);
        }
        AABB blocks = DeckBlocks.of(ghast).worldBounds();
        cir.setReturnValue(blocks != null ? box.minmax(blocks) : box);
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;)"
            + "Lnet/minecraft/resources/Identifier;", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$formTexture(HappyGhastRenderState state, CallbackInfoReturnable<Identifier> cir) {
        if (state.isBaby) {
            return;
        }
        Identifier texture = GhastFormTextures.texture(state.getDataOrDefault(FORM, GhastForm.NORMAL),
                state.getDataOrDefault(HappyGhastShootingFace.SHOOTING, false),
                state.getDataOrDefault(SNORE_FRAME, -1));
        if (texture != null) {
            cir.setReturnValue(texture);
        }
    }
}
