package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.GhastArmorClient;
import io.github.mcchicken811.superhappyghast.client.GhastArmorModel;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Squeezes the body into worn armour, as vanilla squeezes it into a harness. */
@Mixin(HappyGhastModel.class)
// Shadowed fields belong to the model, which sets them.
@SuppressWarnings("NullAway.Init")
abstract class HappyGhastModelMixin {
    @Shadow
    @Final
    private ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;)V",
            at = @At("TAIL"))
    private void superhappyghast$squeezeIntoArmor(HappyGhastRenderState state, CallbackInfo ci) {
        if (GhastArmorClient.wearsArmor(state)) {
            body.xScale *= GhastArmorModel.SQUEEZE;
            body.yScale *= GhastArmorModel.SQUEEZE;
            body.zScale *= GhastArmorModel.SQUEEZE;
        }
    }
}
