package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.client.GhastDeckClient;
import io.github.mcchicken811.superhappyghast.client.PilotPick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Aims at the faces of a Happy Ghast's body only for building. Attacking or picking there with a block in hand reaches
 * what vanilla would find, such as the ghast. A hovering pilot in third person clicks what the crosshair covers.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    public @Nullable HitResult hitResult;

    @WrapOperation(method = "pick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;raycastHitResult(FLnet/minecraft/world/entity/Entity;)"
                    + "Lnet/minecraft/world/phys/HitResult;"))
    private HitResult superhappyghast$pickThroughCrosshair(LocalPlayer player, float partialTick, Entity camera,
            Operation<HitResult> original) {
        return PilotPick.aimed(partialTick, () -> original.call(player, partialTick, camera));
    }

    @WrapMethod(method = "startAttack")
    private boolean superhappyghast$attackGhast(Operation<Boolean> original) {
        HitResult aimed = hitResult;
        HitResult behind = GhastDeckClient.behindBodyFace(aimed);
        hitResult = behind;
        try {
            return original.call();
        } finally {
            superhappyghast$restore(behind, aimed);
        }
    }

    @WrapMethod(method = "continueAttack")
    private void superhappyghast$keepAttackingGhast(boolean down, Operation<Void> original) {
        HitResult aimed = hitResult;
        HitResult behind = GhastDeckClient.behindBodyFace(aimed);
        hitResult = behind;
        try {
            original.call(down);
        } finally {
            superhappyghast$restore(behind, aimed);
        }
    }

    @WrapMethod(method = "pickBlockOrEntity")
    private void superhappyghast$pickGhast(Operation<Void> original) {
        HitResult aimed = hitResult;
        HitResult behind = GhastDeckClient.behindBodyFace(aimed);
        hitResult = behind;
        try {
            original.call();
        } finally {
            superhappyghast$restore(behind, aimed);
        }
    }

    @Unique
    private void superhappyghast$restore(@Nullable HitResult behind, @Nullable HitResult aimed) {
        if (hitResult == behind) {
            hitResult = aimed;
        }
    }
}
