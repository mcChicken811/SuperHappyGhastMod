package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.client.GhastArmorScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opens a Happy Ghast's equipment screen from vanilla's mount screen packet, alongside horses and nautiluses. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleMountScreenOpen", at = @At("TAIL"))
    private void superhappyghast$openHappyGhastScreen(ClientboundMountScreenOpenPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player != null && minecraft.level != null
                && minecraft.level.getEntity(packet.getEntityId()) instanceof HappyGhast ghast) {
            HappyGhastInventoryMenu menu = new HappyGhastInventoryMenu(packet.getContainerId(), player.getInventory(),
                    ghast);
            player.containerMenu = menu;
            GhastArmorScreens.open(minecraft, menu, player.getInventory());
        }
    }
}
