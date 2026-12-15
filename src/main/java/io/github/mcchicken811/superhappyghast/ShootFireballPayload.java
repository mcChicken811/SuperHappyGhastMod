package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Requests one shot. The server determines the mount, origin and aim from the rider.
 *
 * @param power the released charge from 0 to {@value #MAX_POWER}, as a horse sends its jump power
 */
public record ShootFireballPayload(int power) implements CustomPacketPayload {
    /** Channel advertised by servers supporting pilot fireballs. */
    public static final Type<ShootFireballPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shoot_fireball"));

    /** Power of a fully charged shot. */
    public static final int MAX_POWER = 100;

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                ByteBufCodecs.VAR_INT.map(ShootFireballPayload::new, ShootFireballPayload::power));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFireballs.fire(context.player(), request.charge()));
    }

    /**
     * Converts a released charge into a request, rounding down as vanilla does for horse jumps.
     *
     * @param charge the released charge from 0 to 1
     * @return the request
     */
    public static ShootFireballPayload ofCharge(double charge) {
        return new ShootFireballPayload((int) Math.floor(Math.clamp(charge, 0.0, 1.0) * MAX_POWER));
    }

    /**
     * Returns the charge, clamped because the value comes from the client.
     *
     * @return the charge from 0 to 1
     */
    public float charge() {
        return Math.clamp(power, 0, MAX_POWER) / (float) MAX_POWER;
    }

    /**
     * Checks the actual seat even when the ghast temporarily stops accepting movement input.
     *
     * @param rider player requesting a shot
     * @return the live Happy Ghast the player rides in the front seat, or null otherwise
     */
    public static @Nullable HappyGhast frontSeatMount(Player rider) {
        if (rider.isAlive() && !rider.isSpectator() && rider.getVehicle() instanceof HappyGhast ghast
                && ghast.isAlive() && GhastSeats.seatOf(ghast, rider) == SeatChoice.FRONT) {
            return ghast;
        }
        return null;
    }

    @Override
    public Type<ShootFireballPayload> type() {
        return TYPE;
    }
}
