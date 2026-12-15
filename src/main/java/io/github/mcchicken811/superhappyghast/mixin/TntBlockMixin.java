package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps TNT on a Happy Ghast from being lit, by redstone or anything else. It is only for show. */
@Mixin(TntBlock.class)
abstract class TntBlockMixin {
    @Inject(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"),
            cancellable = true)
    private static void superhappyghast$neverOnGhast(Level level, BlockPos pos, @Nullable LivingEntity source,
            ItemStack item, CallbackInfoReturnable<Boolean> cir) {
        if (DeckRegion.at(level, pos) != null) {
            cir.setReturnValue(false);
        }
    }
}
