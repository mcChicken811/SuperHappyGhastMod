package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Requests one shot. The server determines the mount and origin from the rider, and while hovering the aim too.
 *
 * @param power the released charge from 0 to {@value #MAX_POWER}, as a horse sends its jump power
 * @param cursorAim in fly mode, the direction from the rider's eyes to what their cursor covers, otherwise empty
 */
public record ShootFireballPayload(int power, Optional<Vec3> cursorAim) implements CustomPacketPayload {
    /** Channel advertised by servers supporting pilot fireballs. */
    public static final Type<ShootFireballPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shoot_fireball"));

    /** Power of a fully charged shot. */
    public static final int MAX_POWER = 100;

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ShootFireballPayload::power,
                        ByteBufCodecs.optional(Vec3.STREAM_CODEC), ShootFireballPayload::cursorAim,
                        ShootFireballPayload::new));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFireballs.fire(context.player(), request.charge(), request.cursorAim().orElse(null)));
    }

    /**
     * Converts a released charge into a request, rounding down as vanilla does for horse jumps.
     *
     * @param charge the released charge from 0 to 1
     * @param cursorAim the direction the flight cursor points in from the rider's eyes, or null while hovering
     * @return the request
     */
    public static ShootFireballPayload ofCharge(double charge, @Nullable Vec3 cursorAim) {
        return new ShootFireballPayload((int) Math.floor(Math.clamp(charge, 0.0, 1.0) * MAX_POWER),
                Optional.ofNullable(cursorAim));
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
