package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Requests one shot. The server determines the mount, origin and aim from the rider.
 *
 * @param aimingAtBlock whether the crosshair picked a block instead of an entity or empty space
 */
public record ShootFireballPayload(boolean aimingAtBlock) implements CustomPacketPayload {
    /** Channel advertised by servers supporting pilot fireballs. */
    public static final Type<ShootFireballPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shoot_fireball"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                ByteBufCodecs.BOOL.map(ShootFireballPayload::new, ShootFireballPayload::aimingAtBlock));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFireballs.fire(context.player(), request.aimingAtBlock()));
    }

    /**
     * Checks the actual seat even when the ghast temporarily stops accepting movement input.
     *
     * @param rider player requesting a shot
     * @return the live Happy Ghast the player rides in front, or null otherwise
     */
    public static @Nullable HappyGhast frontSeatMount(Player rider) {
        if (rider.isAlive() && !rider.isSpectator() && rider.getVehicle() instanceof HappyGhast ghast
                && ghast.isAlive() && ghast.getFirstPassenger() == rider) {
            return ghast;
        }
        return null;
    }

    @Override
    public Type<ShootFireballPayload> type() {
        return TYPE;
    }
}
