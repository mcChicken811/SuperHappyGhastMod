package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.RiddenGhastTargetGoal;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lets mobs with a brain keep attacking the ghast of a player they are after. */
@Mixin(StopAttackingIfTargetInvalid.class)
abstract class StopAttackingIfTargetInvalidMixin {
    @ModifyVariable(method = "create(Lnet/minecraft/world/entity/ai/behavior/StopAttackingIfTargetInvalid$StopAttackCondition;"
            + "Lnet/minecraft/world/entity/ai/behavior/StopAttackingIfTargetInvalid$TargetErasedCallback;Z)"
            + "Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;", at = @At("HEAD"), argsOnly = true)
    private static StopAttackingIfTargetInvalid.StopAttackCondition superhappyghast$keepRiddenGhast(
            StopAttackingIfTargetInvalid.StopAttackCondition condition) {
        return RiddenGhastTargetGoal.orForItsRiders(condition);
    }
}
