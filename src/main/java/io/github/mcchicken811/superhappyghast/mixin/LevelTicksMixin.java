package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.DeckTicks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.ticks.ScheduledTick;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the scheduled ticks of blocks on Happy Ghasts with the ghast. Fluids don't flow there, so theirs are dropped. */
@Mixin(LevelTicks.class)
abstract class LevelTicksMixin<T> implements DeckTicks {
    @Unique
    private @Nullable ServerLevel superhappyghast$level;

    @Override
    public void superhappyghast$setLevel(ServerLevel level) {
        superhappyghast$level = level;
    }

    @Unique
    private @Nullable DeckBlocks superhappyghast$blocksAt(BlockPos pos) {
        ServerLevel level = superhappyghast$level;
        DeckRegion region = level != null ? DeckRegion.at(level, pos) : null;
        return region != null ? DeckBlocks.of(region.ghast()) : null;
    }

    @Inject(method = "schedule", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked") // The type of tick is checked.
    private void superhappyghast$scheduleOnGhast(ScheduledTick<T> tick, CallbackInfo ci) {
        DeckBlocks blocks = superhappyghast$blocksAt(tick.pos());
        if (blocks != null) {
            ci.cancel();
            if (tick.type() instanceof Block) {
                blocks.schedule((ScheduledTick<Block>) tick);
            }
        }
    }

    @Inject(method = "hasScheduledTick", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$isScheduledOnGhast(BlockPos pos, T type, CallbackInfoReturnable<Boolean> cir) {
        DeckBlocks blocks = superhappyghast$blocksAt(pos);
        if (blocks != null) {
            cir.setReturnValue(type instanceof Block block && blocks.hasScheduledTick(pos, block));
        }
    }

    @Inject(method = "willTickThisTick", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$willTickOnGhast(BlockPos pos, T type, CallbackInfoReturnable<Boolean> cir) {
        DeckBlocks blocks = superhappyghast$blocksAt(pos);
        if (blocks != null) {
            cir.setReturnValue(type instanceof Block block && blocks.willTickThisTick(pos, block));
        }
    }
}
