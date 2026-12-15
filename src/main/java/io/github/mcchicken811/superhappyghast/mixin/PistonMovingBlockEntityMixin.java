package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps blocks that a piston moves on a Happy Ghast from pushing players and mobs. Vanilla compares their place with
 * the block's, which is far above the world, so the push would go anywhere.
 */
@Mixin(PistonMovingBlockEntity.class)
abstract class PistonMovingBlockEntityMixin {
    @Inject(method = {"moveCollidedEntities", "moveStuckEntities"}, at = @At("HEAD"), cancellable = true)
    private static void superhappyghast$pushNobody(Level level, BlockPos pos, float newProgress,
            PistonMovingBlockEntity self, CallbackInfo ci) {
        if (DeckRegion.at(level, pos) != null) {
            ci.cancel();
        }
    }
}
