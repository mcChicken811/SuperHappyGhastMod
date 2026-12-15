package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows the dust of landing on a ghast's block where the faller is, not at the block's position above the world. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyExpressionValue(method = "checkFallDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos superhappyghast$landOnGhast(BlockPos original, @Local(argsOnly = true) BlockPos block) {
        return DeckRegion.inRegions(block.getY()) ? block : original;
    }
}
