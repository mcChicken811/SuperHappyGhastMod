package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.mcchicken811.superhappyghast.deck.DeckCollision;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Lets sand and other falling blocks of a Happy Ghast's build settle on it again. */
@Mixin(FallingBlockEntity.class)
abstract class FallingBlockEntityMixin extends Entity {
    private FallingBlockEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract BlockPos getStartPos();

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/FallingBlockEntity;blockPosition()"
                    + "Lnet/minecraft/core/BlockPos;"))
    private BlockPos superhappyghast$settleOnGhast(BlockPos original) {
        BlockPos settled = onGround() ? DeckCollision.settle(this, getStartPos()) : null;
        return settled != null ? settled : original;
    }
}
