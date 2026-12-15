package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.armor.HappyGhastInventoryMenu;
import io.github.mcchicken811.superhappyghast.client.GhastArmorScreens;
import io.github.mcchicken811.superhappyghast.client.RiderControls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opens a Happy Ghast's equipment screen from vanilla's mount screen packet, alongside horses and nautiluses, and
 * names the leave key in the boarding prompt.
 */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    // Vanilla builds "Press Shift to Dismount" here when this client's player boards a vehicle.
    @WrapOperation(method = "handleSetEntityPassengersPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)"
                    + "Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent superhappyghast$leavePrompt(String key, Object[] args,
            Operation<MutableComponent> original) {
        MutableComponent prompt = RiderControls.leavePrompt(Minecraft.getInstance());
        return prompt != null ? prompt : original.call(key, args);
    }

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
