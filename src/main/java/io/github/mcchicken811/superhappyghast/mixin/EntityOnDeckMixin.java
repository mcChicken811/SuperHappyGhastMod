package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.DeckTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

/**
 * Makes entities walk on the blocks on ghasts as on blocks in the world, and ghasts stop when their blocks meet the
 * world's.
 */
@Mixin(Entity.class)
// Vanilla initializes the shadowed fields.
@SuppressWarnings("NullAway.Init")
abstract class EntityOnDeckMixin {
    @Shadow
    public Optional<BlockPos> mainSupportingBlockPos;

    @Shadow
    @Final
    private InsideBlockEffectApplier.StepBasedCollector insideEffectCollector;

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract float maxUpStep();

    @Shadow
    public abstract boolean onGround();

    // Private in vanilla. Mixin replaces these bodies with calls to the real methods.
    @Shadow
    private static List<VoxelShape> collectCollidersIgnoringWorldBorder(@Nullable Entity source, Level level,
            List<VoxelShape> entityColliders, AABB boundingBox) {
        throw new AssertionError();
    }

    @Shadow
    private static float[] collectCandidateStepUpHeights(AABB boundingBox, List<VoxelShape> colliders,
            float maxStepHeight, float stepHeightToSkip) {
        throw new AssertionError();
    }

    @Shadow
    private static Vec3 collideWithShapes(Vec3 movement, AABB boundingBox, List<VoxelShape> shapes) {
        throw new AssertionError();
    }

    @WrapMethod(method = "collide")
    private Vec3 superhappyghast$collideOnGhasts(Vec3 movement, Operation<Vec3> original) {
        Entity self = (Entity) (Object) this;
        AABB area = getBoundingBox().expandTowards(movement).expandTowards(0.0, maxUpStep(), 0.0);
        Vec3 allowed = DeckCollision.colliders(level(), self, area).isEmpty() ? original.call(movement)
                : superhappyghast$collide(movement, area);
        return self instanceof HappyGhast ghast ? DeckTerrain.stop(ghast, allowed) : allowed;
    }

    // Vanilla's own steps, which mods such as Lithium replace by ones that only know the colliders of whole entities.
    @Unique
    private Vec3 superhappyghast$collide(Vec3 movement, AABB area) {
        Entity self = (Entity) (Object) this;
        AABB box = getBoundingBox();
        List<VoxelShape> entities = level().getEntityCollisions(self, area);
        Vec3 allowed = collideWithShapes(movement, box,
                collectCollidersIgnoringWorldBorder(self, level(), entities, box.expandTowards(movement)));
        boolean landed = movement.y != allowed.y && movement.y < 0.0;
        boolean blocked = movement.x != allowed.x || movement.z != allowed.z;
        if (maxUpStep() <= 0.0F || !blocked || !landed && !onGround()) {
            return allowed;
        }
        AABB grounded = landed ? box.move(0.0, allowed.y, 0.0) : box;
        AABB stepArea = grounded.expandTowards(movement.x, maxUpStep(), movement.z);
        if (!landed) {
            stepArea = stepArea.expandTowards(0.0, -1.0E-5, 0.0);
        }
        List<VoxelShape> colliders = collectCollidersIgnoringWorldBorder(self, level(), entities, stepArea);
        for (float height : collectCandidateStepUpHeights(grounded, colliders, maxUpStep(), (float) allowed.y)) {
            Vec3 stepped = collideWithShapes(new Vec3(movement.x, height, movement.z), grounded, colliders);
            if (stepped.horizontalDistanceSqr() > allowed.horizontalDistanceSqr()) {
                return stepped.add(0.0, grounded.minY - box.minY, 0.0);
            }
        }
        return allowed;
    }

    // Remembering the block under someone's feet gives steps their sound, ice its slide and slime its bounce.
    @WrapOperation(method = "checkSupportingBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;findSupportingBlock(Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/AABB;)Ljava/util/Optional;"))
    private Optional<BlockPos> superhappyghast$standOnGhast(Level level, Entity entity, AABB below,
            Operation<Optional<BlockPos>> original) {
        return Optional.ofNullable(DeckCollision.support(entity, below, original.call(level, entity, below)
                .orElse(null)));
    }

    @ModifyReturnValue(method = "getOnPos(F)Lnet/minecraft/core/BlockPos;", at = @At("RETURN"))
    private BlockPos superhappyghast$belowOnGhast(BlockPos original, float depth) {
        BlockPos support = mainSupportingBlockPos.orElse(null);
        BlockPos below = support != null && DeckRegion.inRegions(support.getY())
                ? DeckCollision.below((Entity) (Object) this, support, depth) : null;
        return below != null ? below : original;
    }

    // Ladders, vines and scaffolding on a ghast can be climbed.
    @ModifyReturnValue(method = "getInBlockState", at = @At("RETURN"))
    private BlockState superhappyghast$inBlockOnGhast(BlockState original) {
        if (!original.isAir()) {
            return original;
        }
        BlockState around = DeckCollision.around((Entity) (Object) this);
        return around != null ? around : original;
    }

    @Inject(method = "applyEffectsFromBlocks(Ljava/util/List;Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/InsideBlockEffectApplier$StepBasedCollector;"
                    + "applyAndClear(Lnet/minecraft/world/entity/Entity;)V"))
    private void superhappyghast$touchBlocksOnGhasts(CallbackInfo ci) {
        DeckCollision.touch((Entity) (Object) this, insideEffectCollector);
    }

    // Vanilla keeps the chips of a sprint over the block they come from, which is far above the world.
    @ModifyExpressionValue(method = "spawnSprintParticle", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos superhappyghast$sprintOnGhast(BlockPos original, @Local(ordinal = 0) BlockPos block) {
        return DeckRegion.inRegions(block.getY()) ? block : original;
    }
}
