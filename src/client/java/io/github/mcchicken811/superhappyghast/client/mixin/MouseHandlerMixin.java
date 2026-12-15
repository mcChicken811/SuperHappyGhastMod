package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Drags the flight cursor with the mouse instead of turning the view, and ignores the hotbar wheel in fly mode. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    // Vanilla has already applied the sensitivity and inversion options.
    @WrapWithCondition(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean superhappyghast$dragFlightCursor(LocalPlayer player, double x, double y) {
        return !FlightControls.dragCursor(x, y);
    }

    @WrapWithCondition(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
    private boolean superhappyghast$keepSlotWhileFlying(Inventory inventory, int slot) {
        return !FlightControls.inFlyMode();
    }
}
