package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Answers for the blocks on Happy Ghasts when code asks a chunk instead of the level, as Lithium does for redstone
 * dust. {@code LevelMixin} hands out the ghast's own chunk for positions in its region.
 */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @Shadow
    public abstract Level getLevel();

    @Unique
    private @Nullable DeckRegion superhappyghast$region(BlockPos pos) {
        return DeckRegion.inRegions(pos.getY()) ? DeckRegion.at(getLevel(), pos) : null;
    }

    @ModifyReturnValue(method = "getBlockState(Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
    private BlockState superhappyghast$deckState(BlockState original, BlockPos pos) {
        DeckRegion region = superhappyghast$region(pos);
        return region != null ? region.stateAt(pos) : original;
    }

    @ModifyReturnValue(method = "getFluidState(Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/material/FluidState;", at = @At("RETURN"))
    private FluidState superhappyghast$deckFluid(FluidState original, BlockPos pos) {
        DeckRegion region = superhappyghast$region(pos);
        return region != null ? region.stateAt(pos).getFluidState() : original;
    }

    // Before vanilla, which would make the chunk a second block entity for the block.
    @Inject(method = "getBlockEntity(Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/chunk/LevelChunk$EntityCreationType;)"
            + "Lnet/minecraft/world/level/block/entity/BlockEntity;", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$deckEntity(BlockPos pos, LevelChunk.EntityCreationType creation,
            CallbackInfoReturnable<@Nullable BlockEntity> cir) {
        DeckRegion region = superhappyghast$region(pos);
        if (region != null) {
            DeckBlock block = region.block(pos);
            cir.setReturnValue(block != null ? block.entity() : null);
        }
    }
}
