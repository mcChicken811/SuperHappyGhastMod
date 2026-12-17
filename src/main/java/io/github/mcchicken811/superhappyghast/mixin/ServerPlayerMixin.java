package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.armor.GhastInventoryOpener;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.deck.DeckBeds;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Opens a Happy Ghast's equipment screen with vanilla's mount screen packet, as horses and nautiluses do, and lets
 * players sleep in beds on ghasts without setting their spawn point.
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin implements GhastInventoryOpener {
    @Shadow
    private int containerCounter;

    @Shadow
    public abstract void closeContainer();

    // Private in vanilla. Mixin replaces these bodies with calls to the real methods.
    @Shadow
    private void nextContainerCounter() {
        throw new AssertionError();
    }

    @Shadow
    private void initMenu(AbstractContainerMenu menu) {
        throw new AssertionError();
    }

    @Override
    public void superhappyghast$openHappyGhastInventory(HappyGhast ghast) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.containerMenu != self.inventoryMenu) {
            closeContainer();
        }
        nextContainerCounter();
        // No chest columns. The client recognises the ghast from its entity id.
        self.connection.send(new ClientboundMountScreenOpenPacket(containerCounter, 0, ghast.getId()));
        self.containerMenu = new HappyGhastInventoryMenu(containerCounter, self.getInventory(), ghast);
        initMenu(self.containerMenu);
    }

    @ModifyReturnValue(method = "isReachableBedBlock", at = @At("RETURN"))
    private boolean superhappyghast$reachBedOnGhast(boolean original, BlockPos bed) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        DeckRegion region = DeckRegion.at(self.level(), bed);
        return region != null ? DeckBeds.isReachable(self, region, bed) : original;
    }

    // Nobody could respawn in a bed that flies about.
    @ModifyExpressionValue(method = "startSleepInBed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/attribute/BedRule;canSetSpawn(Lnet/minecraft/world/level/Level;)Z"))
    private boolean superhappyghast$noSpawnOnGhast(boolean original, @Local(argsOnly = true) BlockPos bed) {
        return original && !DeckRegion.inRegions(bed.getY());
    }

    @WrapMethod(method = "stopSleepInBed")
    private void superhappyghast$sitUpInFlight(boolean forceful, boolean updateList, Operation<Void> original) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        DeckRegion region = DeckBeds.region(self);
        original.call(forceful, updateList);
        // Vanilla wakes a player like this when they leave the game.
        boolean leaving = forceful && !updateList;
        if (region != null && !leaving) {
            DeckBeds.sitUp(self, region.ghast());
        }
    }
}
