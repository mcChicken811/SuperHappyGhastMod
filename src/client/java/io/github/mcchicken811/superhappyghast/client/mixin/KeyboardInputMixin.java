package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.RiderControls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Withholds sneak while riding a Happy Ghast on a server with the mod. The server dismounts a rider who sneaks, so
 * this leaves the leave key as the only way off and frees Shift for descending.
 */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void superhappyghast$leaveKeyReplacesSneak(CallbackInfo ci) {
        ClientInput input = (ClientInput) (Object) this;
        Input keys = input.keyPresses;
        if (keys.shift() && RiderControls.replacesSneak(Minecraft.getInstance())) {
            input.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), false,
                    keys.sprint());
        }
    }
}
