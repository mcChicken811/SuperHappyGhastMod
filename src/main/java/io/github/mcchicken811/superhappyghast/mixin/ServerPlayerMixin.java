package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.armor.GhastInventoryOpener;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Opens a Happy Ghast's equipment screen with vanilla's mount screen packet, as horses and nautiluses do. */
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
}
