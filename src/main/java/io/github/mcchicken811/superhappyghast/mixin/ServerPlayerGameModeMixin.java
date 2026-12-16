package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.DeckView;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lets players use and break blocks on Happy Ghasts, although their region is above the world's height limit. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    // Blocks turn to the player as they look from the ghast.
    @WrapMethod(method = "useItemOn")
    private InteractionResult superhappyghast$useOnGhast(ServerPlayer player, Level level, ItemStack stack,
            InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        InteractionResult result = DeckView.during(player, hit.getBlockPos(),
                () -> original.call(player, level, stack, hand, hit));
        // The player's game may have used up a block for a square that someone else was quicker to fill. Vanilla only
        // sends the blocks again, so send the items too, as its useItem does.
        if (!result.consumesAction() && stack.getItem() instanceof BlockItem
                && DeckRegion.inRegions(hit.getBlockPos().getY())) {
            player.inventoryMenu.sendAllDataToRemote();
        }
        return result;
    }

    @ModifyExpressionValue(method = "useItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;isSecondaryUseActive()Z"))
    private boolean superhappyghast$buildAgainstShow(boolean original, @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockHitResult hit) {
        return original || GhastDeck.isOnlyForShow(level, hit.getBlockPos());
    }

    @ModifyVariable(method = "handleBlockBreakAction", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int superhappyghast$breakAboveLimit(int maxY, @Local(argsOnly = true) BlockPos pos) {
        return DeckRegion.inRegions(pos.getY()) ? Integer.MAX_VALUE : maxY;
    }
}
