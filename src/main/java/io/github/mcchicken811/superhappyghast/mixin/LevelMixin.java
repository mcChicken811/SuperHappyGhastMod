package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import io.github.mcchicken811.superhappyghast.deck.DeckLevel;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Answers for the regions where Happy Ghasts' blocks live, far above any normal world. Vanilla declines such positions, so
 * these change its answer only there, after it has run.
 */
@Mixin(Level.class)
abstract class LevelMixin implements LevelAccessor, DeckLevel {
    // Created on first use, because vanilla's constructor can ask before field initializers run.
    @Unique
    private @Nullable Set<HappyGhast> superhappyghast$ghastsWithBlocks;

    @Override
    public Set<HappyGhast> superhappyghast$ghastsWithBlocks() {
        Set<HappyGhast> ghasts = superhappyghast$ghastsWithBlocks;
        if (ghasts == null) {
            ghasts = new LinkedHashSet<>();
            superhappyghast$ghastsWithBlocks = ghasts;
        }
        return ghasts;
    }

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState superhappyghast$deckState(BlockState original, BlockPos pos) {
        if (DeckRegion.inRegions(pos.getY())) {
            DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
            return region != null ? region.stateAt(pos) : original;
        }
        return original;
    }

    @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
    private FluidState superhappyghast$deckFluid(FluidState original, BlockPos pos) {
        if (DeckRegion.inRegions(pos.getY())) {
            DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
            return region != null ? region.stateAt(pos).getFluidState() : original;
        }
        return original;
    }

    @ModifyReturnValue(method = "getBlockEntity", at = @At("RETURN"))
    private @Nullable BlockEntity superhappyghast$deckEntity(@Nullable BlockEntity original, BlockPos pos) {
        DeckBlock block = DeckRegion.inRegions(pos.getY()) ? superhappyghast$blockAt(pos) : null;
        return block != null ? block.entity() : original;
    }

    @ModifyReturnValue(method = "setBlock(Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private boolean superhappyghast$setDeckBlock(boolean original, BlockPos pos, BlockState state, int flags,
            int limit) {
        if (!original && DeckRegion.inRegions(pos.getY())) {
            DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
            return region != null && DeckBlocks.of(region.ghast()).set(region.cell(pos), state, flags, limit);
        }
        return original;
    }

    @ModifyReturnValue(method = "isLoaded", at = @At("RETURN"))
    private boolean superhappyghast$deckIsLoaded(boolean original, BlockPos pos) {
        return original || DeckRegion.at((Level) (Object) this, pos) != null;
    }

    // Code that asks for the chunk around a deck block gets the ghast's, instead of loading one far away.
    @ModifyVariable(method = "getChunkAt", at = @At("HEAD"), argsOnly = true)
    private BlockPos superhappyghast$chunkOfGhast(BlockPos pos) {
        DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
        return region != null ? region.ghast().blockPosition() : pos;
    }

    // Blocks look for players and items around them, which are around the ghast.
    @ModifyVariable(method = {
            "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;)Ljava/util/List;",
            "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;Ljava/util/List;I)V",
            "hasEntities"}, at = @At("HEAD"), argsOnly = true)
    private AABB superhappyghast$searchAroundGhast(AABB box) {
        return DeckRegion.relocate((Level) (Object) this, box);
    }

    private @Nullable DeckBlock superhappyghast$blockAt(BlockPos pos) {
        DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
        return region != null ? region.block(pos) : null;
    }

    // Pistons bring the block entity for the block they move.
    @Inject(method = "setBlockEntity", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$setDeckEntity(BlockEntity entity, CallbackInfo ci) {
        if (DeckRegion.inRegions(entity.getBlockPos().getY())) {
            DeckBlock block = superhappyghast$blockAt(entity.getBlockPos());
            if (block != null) {
                block.setEntity(entity);
                ci.cancel();
            }
        }
    }

    @Inject(method = "removeBlockEntity", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$removeDeckEntity(BlockPos pos, CallbackInfo ci) {
        if (DeckRegion.inRegions(pos.getY())) {
            DeckBlock block = superhappyghast$blockAt(pos);
            if (block != null) {
                block.setEntity(null);
                ci.cancel();
            }
        }
    }

    // Everything in a region can be asked about, the empty space included.
    @Override
    @SuppressWarnings("deprecation") // Vanilla's blocks still ask this way.
    public boolean hasChunkAt(BlockPos pos) {
        return DeckRegion.at((Level) (Object) this, pos) != null || LevelAccessor.super.hasChunkAt(pos);
    }

    // Compares a block for a ghast with who stands there on the ghast.
    @Override
    public boolean isUnobstructed(@Nullable Entity source, VoxelShape shape) {
        return !shape.isEmpty() && DeckRegion.inRegions(shape.bounds().minY)
                ? !GhastDeck.isObstructed((Level) (Object) this, shape)
                : LevelAccessor.super.isUnobstructed(source, shape);
    }

    // Blocks on ghasts are solid.
    @Override
    public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB area) {
        List<VoxelShape> entities = LevelAccessor.super.getEntityCollisions(source, area);
        List<VoxelShape> blocks = DeckCollision.colliders((Level) (Object) this, source, area);
        return blocks.isEmpty() ? entities : entities.isEmpty() ? blocks
                : Stream.concat(entities.stream(), blocks.stream()).toList();
    }

    // Vanilla looks into chunks, and a region has none.
    @Override
    public Iterable<VoxelShape> getBlockCollisionsFromContext(CollisionContext context, AABB box) {
        return DeckRegion.inRegions(box.minY) ? DeckCollision.inRegion((Level) (Object) this, context, box)
                : LevelAccessor.super.getBlockCollisionsFromContext(context, box);
    }

    // Vanilla asks this only for things that fly or strike, not for what a player aims at.
    @Override
    public BlockHitResult clipIncludingBorder(ClipContext clip) {
        BlockHitResult hit = LevelAccessor.super.clipIncludingBorder(clip);
        return ((ClipContextAccessor) clip).superhappyghast$collisionContext() instanceof EntityCollisionContext context
                && context.getEntity() instanceof Projectile projectile
                ? DeckCollision.clip((Level) (Object) this, projectile, clip, hit) : hit;
    }

    // A block on a ghast is lit by the world around the ghast and by the other blocks there.
    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        DeckRegion region = DeckRegion.at((Level) (Object) this, pos);
        if (region == null) {
            return LevelAccessor.super.getBrightness(layer, pos);
        }
        int world = LevelAccessor.super.getBrightness(layer, BlockPos.containing(region.centre(pos)));
        return DeckBlocks.of(region.ghast()).light(layer, region.cell(pos), world);
    }

    @Override
    public @Nullable Player getNearestPlayer(double x, double y, double z, double range,
            @Nullable Predicate<Entity> predicate) {
        DeckRegion region = DeckRegion.at((Level) (Object) this, x, y, z);
        Vec3 at = region != null ? region.toWorld(x, y, z) : null;
        return at != null ? LevelAccessor.super.getNearestPlayer(at.x, at.y, at.z, range, predicate)
                : LevelAccessor.super.getNearestPlayer(x, y, z, range, predicate);
    }
}
