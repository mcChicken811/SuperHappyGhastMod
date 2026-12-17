package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckVibrations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Measures how far someone is who steps on a sculk sensor on a Happy Ghast from the sensor on the ghast. */
@Mixin(VibrationSystem.Listener.class)
abstract class VibrationListenerMixin {
    @ModifyVariable(method = "forceScheduleVibration", at = @At("HEAD"), argsOnly = true)
    private Vec3 superhappyghast$stepOnGhast(Vec3 origin, @Local(argsOnly = true) ServerLevel level) {
        return DeckVibrations.nextTo(level, (GameEventListener) this, origin);
    }
}
