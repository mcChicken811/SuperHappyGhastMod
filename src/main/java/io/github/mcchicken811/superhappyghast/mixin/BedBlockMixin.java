package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Makes a bed on a Happy Ghast explode where the ghast is, in dimensions where beds do. */
@Mixin(BedBlock.class)
abstract class BedBlockMixin {
    @ModifyExpressionValue(method = "destroyOnUse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)"
                    + "Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 superhappyghast$explodeAtGhast(Vec3 original, @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockPos pos) {
        DeckRegion region = DeckRegion.at(level, pos);
        return region != null ? region.centre(pos) : original;
    }
}
