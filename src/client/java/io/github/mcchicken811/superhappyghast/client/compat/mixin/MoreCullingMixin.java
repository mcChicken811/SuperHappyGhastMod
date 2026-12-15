package io.github.mcchicken811.superhappyghast.client.compat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the text of deck signs with MoreCulling, which hides a sign's text if the camera is behind the sign's position.
 * A deck sign's position is in its ghast's region, far from the camera.
 */
@Pseudo
@Mixin(targets = "ca.fxco.moreculling.utils.CullingUtils", remap = false)
abstract class MoreCullingMixin {
    @ModifyReturnValue(method = "cullSignText", at = @At("RETURN"), require = 0)
    private static boolean superhappyghast$keepDeckSignText(boolean visible, BlockPos pos) {
        return visible || DeckRegion.inRegions(pos.getY());
    }
}
