package io.github.mcchicken811.superhappyghast;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Requests one shot. The server determines the mount and origin from the rider, and the aim too without a direction.
 *
 * @param power the released charge from 0 to {@value #MAX_POWER}, as a horse sends its jump power
 * @param cursorAim the direction from the rider's eyes to what their cursor covers in fly mode, or their crosshair in
 *     the pilot's third-person view. Empty when they aim along their look.
 * @param lock in fly mode, the mob the rider's aim is locked onto, if any
 */
public record ShootFireballPayload(int power, Optional<Vec3> cursorAim, Optional<Lock> lock)
        implements CustomPacketPayload {
    /** Channel advertised by servers supporting pilot fireballs. */
    public static final Type<ShootFireballPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "shoot_fireball"));

    /** Power of a fully charged shot. */
    public static final int MAX_POWER = 100;

    /** Longest distance, in blocks, at which a rider can aim at a block or a mob. */
    public static final double MAX_AIM_RANGE = 128.0;

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ShootFireballPayload::power,
                        ByteBufCodecs.optional(Vec3.STREAM_CODEC), ShootFireballPayload::cursorAim,
                        ByteBufCodecs.optional(Lock.STREAM_CODEC), ShootFireballPayload::lock,
                        ShootFireballPayload::new));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFireballs.fire(context.player(), request.charge(), request.cursorAim().orElse(null),
                        request.lock().orElse(null), MAX_AIM_RANGE));
    }

    /**
     * Converts a released charge into a request, rounding down as vanilla does for horse jumps.
     *
     * @param charge the released charge from 0 to 1
     * @param cursorAim the direction from the rider's eyes to what they aim at, or null to follow their look
     * @param lock the mob the aim is locked onto, or null
     * @return the request
     */
    public static ShootFireballPayload ofCharge(double charge, @Nullable Vec3 cursorAim, @Nullable Lock lock) {
        return new ShootFireballPayload((int) Math.floor(Math.clamp(charge, 0.0, 1.0) * MAX_POWER),
                Optional.ofNullable(cursorAim), Optional.ofNullable(lock));
    }

    /**
     * Returns whether a pilot's aim can lock onto an entity. Distance and cover are checked separately.
     *
     * @param ghast the pilot's ghast
     * @param entity the entity
     * @return true for living hostile mobs that aren't riding the ghast
     */
    public static boolean isTarget(HappyGhast ghast, Entity entity) {
        return entity instanceof Mob && entity instanceof Enemy && entity.isAlive()
                && !ghast.hasIndirectPassenger(entity);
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

    /**
     * An aim locked onto a mob.
     *
     * @param mobId the mob's network ID
     * @param offset where the shot aims, from the middle of the mob: ahead of a moving one, and off by the aim's sway
     */
    public record Lock(int mobId, Vec3 offset) {
        /** Longest accepted offset, in blocks. */
        public static final double MAX_OFFSET = 64.0;

        static final StreamCodec<ByteBuf, Lock> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Lock::mobId,
                Vec3.STREAM_CODEC, Lock::offset,
                Lock::new);
    }

    @Override
    public Type<ShootFireballPayload> type() {
        return TYPE;
    }
}
