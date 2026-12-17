package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the dust of landing on a ghast's block where the faller is, not at the block's position above the world, and
 * puts those who sleep on a ghast where its bed is.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyExpressionValue(method = "checkFallDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos superhappyghast$landOnGhast(BlockPos original, @Local(argsOnly = true) BlockPos block) {
        return DeckRegion.inRegions(block.getY()) ? block : original;
    }

    // Sleepers lie where the bed is in the world, not at its position far above.
    @Inject(method = "setPosToBed(DLnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$lieOnGhast(double height, BlockPos bed, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        DeckRegion region = DeckRegion.at(self.level(), bed);
        if (region != null) {
            DeckBeds.layDown(self, region, bed, height);
            ci.cancel();
        }
    }

    // Vanilla would move them to the bed's position first. With that forgotten, it only does the rest.
    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void superhappyghast$getUpOnGhast(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        DeckRegion region = DeckBeds.region(self);
        if (region != null) {
            self.getSleepingPos().ifPresent(bed -> DeckBeds.getUp(self, region, bed));
            self.clearSleepingPos();
        }
    }
}
