package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.FlightControls;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps a pilot in fly mode, whose mouse steers, from attacking, using, dropping or switching items, or the inventory. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void superhappyghast$onlyFlyWhileFlying(CallbackInfo ci) {
        if (FlightControls.inFlyMode()) {
            FlightControls.dropBlockedPresses(((Minecraft) (Object) this).options);
        }
    }

    // A held use key repeats without queued presses.
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$useNothingWhileFlying(CallbackInfo ci) {
        if (FlightControls.inFlyMode()) {
            ci.cancel();
        }
    }

    // As does a held attack key, which breaks blocks.
    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
    private boolean superhappyghast$breakNothingWhileFlying(boolean down) {
        return down && !FlightControls.inFlyMode();
    }
}
