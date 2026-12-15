package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.FleeControls;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaves a fleeing pilot only the flight controls: no attacking, using, dropping or switching items, or inventory. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void superhappyghast$onlyFlyWhileFleeing(CallbackInfo ci) {
        if (FleeControls.isFleeing()) {
            FleeControls.dropBlockedPresses(((Minecraft) (Object) this).options);
        }
    }

    // A held use key repeats without queued presses.
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$useNothingWhileFleeing(CallbackInfo ci) {
        if (FleeControls.isFleeing()) {
            ci.cancel();
        }
    }

    // As does a held attack key, which breaks blocks.
    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
    private boolean superhappyghast$breakNothingWhileFleeing(boolean down) {
        return down && !FleeControls.isFleeing();
    }
}
