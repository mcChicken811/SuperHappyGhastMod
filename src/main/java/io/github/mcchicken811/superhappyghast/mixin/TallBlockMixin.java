package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets doors and tall plants stand on a Happy Ghast, although its region is above the world's height limit. */
@Mixin({DoorBlock.class, DoublePlantBlock.class})
abstract class TallBlockMixin {
    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getMaxY()I"))
    private int superhappyghast$noLimitOnGhast(Level level, Operation<Integer> original,
            @Local(argsOnly = true) BlockPlaceContext context) {
        return DeckRegion.inRegions(context.getClickedPos().getY()) ? Integer.MAX_VALUE : original.call(level);
    }
}
