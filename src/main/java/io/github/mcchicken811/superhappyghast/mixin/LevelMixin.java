package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.TickPriority;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Predicate;

/**
 * Answers for the cells where Happy Ghasts' deck blocks live, far above any world. Vanilla declines such positions, so
 * these change its answer only there, after it has run.
 */
@Mixin(Level.class)
abstract class LevelMixin implements LevelAccessor {
    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState superhappyghast$deckState(BlockState original, BlockPos pos) {
        if (DeckCell.inCells(pos.getY())) {
            DeckCell cell = DeckCell.at((Level) (Object) this, pos);
            return cell != null ? cell.stateAt(pos) : original;
        }
        return original;
    }

    @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
    private FluidState superhappyghast$deckFluid(FluidState original, BlockPos pos) {
        if (DeckCell.inCells(pos.getY())) {
            DeckCell cell = DeckCell.at((Level) (Object) this, pos);
            return cell != null ? cell.stateAt(pos).getFluidState() : original;
        }
        return original;
    }

    @ModifyReturnValue(method = "getBlockEntity", at = @At("RETURN"))
    private @Nullable BlockEntity superhappyghast$deckEntity(@Nullable BlockEntity original, BlockPos pos) {
        DeckBlock block = DeckCell.inCells(pos.getY()) ? superhappyghast$blockAt(pos) : null;
        return block != null ? block.entity() : original;
    }

    @ModifyReturnValue(method = "setBlock(Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private boolean superhappyghast$setDeckBlock(boolean original, BlockPos pos, BlockState state, int flags,
            int limit) {
        if (!original && DeckCell.inCells(pos.getY())) {
            DeckCell cell = DeckCell.at((Level) (Object) this, pos);
            return cell != null && pos.equals(cell.anchor())
                    && DeckBlocks.of(cell.ghast()).set(cell.spot(), state, flags);
        }
        return original;
    }

    @ModifyReturnValue(method = "isLoaded", at = @At("RETURN"))
    private boolean superhappyghast$deckIsLoaded(boolean original, BlockPos pos) {
        return original || DeckCell.inCells(pos.getY()) && superhappyghast$blockAt(pos) != null;
    }

    // Code that asks for the chunk around a deck block gets the ghast's, instead of loading one at the cell.
    @ModifyVariable(method = "getChunkAt", at = @At("HEAD"), argsOnly = true)
    private BlockPos superhappyghast$chunkOfGhast(BlockPos pos) {
        DeckCell cell = DeckCell.at((Level) (Object) this, pos);
        return cell != null ? cell.ghast().blockPosition() : pos;
    }

    // Blocks look for players and items around them, which are around the ghast.
    @ModifyVariable(method = {
            "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;)Ljava/util/List;",
            "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;Ljava/util/List;I)V",
            "hasEntities"}, at = @At("HEAD"), argsOnly = true)
    private AABB superhappyghast$searchAroundGhast(AABB box) {
        return DeckCell.relocate((Level) (Object) this, box);
    }

    private @Nullable DeckBlock superhappyghast$blockAt(BlockPos pos) {
        DeckCell cell = DeckCell.at((Level) (Object) this, pos);
        return cell != null && pos.equals(cell.anchor()) ? cell.block() : null;
    }

    // Everything in a cell can be asked about, the empty space included.
    @Override
    @SuppressWarnings("deprecation") // Vanilla's blocks still ask this way.
    public boolean hasChunkAt(BlockPos pos) {
        return DeckCell.at((Level) (Object) this, pos) != null || LevelAccessor.super.hasChunkAt(pos);
    }

    // The ghast and its riders don't get in the way of a block on the deck.
    @Override
    public boolean isUnobstructed(@Nullable Entity source, VoxelShape shape) {
        return !shape.isEmpty() && DeckCell.inCells(shape.bounds().minY)
                || LevelAccessor.super.isUnobstructed(source, shape);
    }

    @Override
    public void scheduleTick(BlockPos pos, Block type, int delay) {
        if (!superhappyghast$scheduleOnDeck(pos, type, delay)) {
            LevelAccessor.super.scheduleTick(pos, type, delay);
        }
    }

    @Override
    public void scheduleTick(BlockPos pos, Block type, int delay, TickPriority priority) {
        if (!superhappyghast$scheduleOnDeck(pos, type, delay)) {
            LevelAccessor.super.scheduleTick(pos, type, delay, priority);
        }
    }

    private boolean superhappyghast$scheduleOnDeck(BlockPos pos, Block type, int delay) {
        if (!DeckCell.inCells(pos.getY())) {
            return false;
        }
        DeckBlock block = superhappyghast$blockAt(pos);
        if (block != null) {
            block.schedule(type, delay);
        }
        return true;
    }

    @Override
    public @Nullable Player getNearestPlayer(double x, double y, double z, double range,
            @Nullable Predicate<Entity> predicate) {
        DeckCell cell = DeckCell.at((Level) (Object) this, x, y, z);
        Vec3 at = cell != null ? cell.toWorld(x, y, z) : null;
        return at != null ? LevelAccessor.super.getNearestPlayer(at.x, at.y, at.z, range, predicate)
                : LevelAccessor.super.getNearestPlayer(x, y, z, range, predicate);
    }
}
