package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Sends a deck block's sounds and events to the players near its ghast. The packets keep the region's position, which the
 * client turns into the ghast's.
 */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @WrapMethod(method = "broadcast")
    private void superhappyghast$broadcastFromGhast(@Nullable Player except, double x, double y, double z,
            double range, ResourceKey<Level> dimension, Packet<?> packet, Operation<Void> original) {
        ServerLevel level = DeckRegion.inRegions(y) ? ((PlayerList) (Object) this).getServer().getLevel(dimension) : null;
        DeckRegion region = level != null ? DeckRegion.at(level, x, y, z) : null;
        Vec3 at = region != null ? region.toWorld(x, y, z) : new Vec3(x, y, z);
        original.call(except, at.x, at.y, at.z, range, dimension, packet);
    }
}
