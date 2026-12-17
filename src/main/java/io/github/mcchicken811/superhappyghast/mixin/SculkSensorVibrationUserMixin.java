package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets sculk sensors on Happy Ghasts act on what they hear. Vanilla waits until the chunks around a sensor tick, which a
 * region's never do. A ghast only ticks in chunks that do.
 */
@Mixin(targets = "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser")
// Vanilla initializes the shadowed field.
@SuppressWarnings("NullAway.Init")
abstract class SculkSensorVibrationUserMixin {
    @Shadow
    @Final
    protected BlockPos blockPos;

    @ModifyReturnValue(method = "requiresAdjacentChunksToBeTicking", at = @At("RETURN"))
    private boolean superhappyghast$noChunksOnGhast(boolean original) {
        return original && !DeckRegion.inRegions(blockPos.getY());
    }
}
