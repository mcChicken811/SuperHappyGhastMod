package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.client.PilotPick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets a hovering pilot in third person click what the crosshair covers. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @WrapOperation(method = "pick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;raycastHitResult(FLnet/minecraft/world/entity/Entity;)"
                    + "Lnet/minecraft/world/phys/HitResult;"))
    private HitResult superhappyghast$pickThroughCrosshair(LocalPlayer player, float partialTick, Entity camera,
            Operation<HitResult> original) {
        return PilotPick.aimed(partialTick, () -> original.call(player, partialTick, camera));
    }
}
