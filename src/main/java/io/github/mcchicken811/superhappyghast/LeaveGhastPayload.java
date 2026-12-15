package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;

/**
 * Asks the server to take the sender off the Happy Ghast they ride. Modded clients send it from the rebindable leave
 * key instead of sneaking, which vanilla uses to dismount.
 */
public record LeaveGhastPayload() implements CustomPacketPayload {
    /** The only request. It carries no data. */
    public static final LeaveGhastPayload INSTANCE = new LeaveGhastPayload();

    /** Channel advertised by servers that let riders leave a Happy Ghast with the leave key. */
    public static final Type<LeaveGhastPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "leave_ghast"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, StreamCodec.unit(INSTANCE));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) -> leave(context.player()));
    }

    /**
     * Dismounts a rider from a Happy Ghast in any seat, as sneaking does in vanilla. Riders of other vehicles stay on.
     *
     * @param rider player asking to leave
     * @return whether the rider left a Happy Ghast
     */
    public static boolean leave(Player rider) {
        if (rider.getVehicle() instanceof HappyGhast) {
            rider.stopRiding();
            return true;
        }
        return false;
    }

    @Override
    public Type<LeaveGhastPayload> type() {
        return TYPE;
    }
}
