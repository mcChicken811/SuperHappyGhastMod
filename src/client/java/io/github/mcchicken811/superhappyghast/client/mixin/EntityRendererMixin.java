package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.client.GhastDeckClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws the four ropes of a boat or animal hanging from a Happy Ghast to its body as drawn, tilt and all, and lights a
 * ghast and its riders with the blocks on its deck.
 */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @ModifyReturnValue(method = "getBlockLightLevel", at = @At("RETURN"))
    private int superhappyghast$lightFromDeck(int light, Entity entity) {
        return GhastDeckClient.blockLight(entity, light);
    }

    // The second turn is the holder's, for four ropes. The others are the hanging entity's own.
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;yRot(F)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private Vec3 superhappyghast$tieToTiltedBody(Vec3 point, float radians, Operation<Vec3> original,
            @Local(ordinal = 1) Entity holder, @Local(argsOnly = true) float partialTick) {
        return holder instanceof HappyGhast ghast
                ? GhastFrame.fromFeet(ghast, point, GhastFrame.rotation(ghast, partialTick))
                : original.call(point, radians);
    }
}
