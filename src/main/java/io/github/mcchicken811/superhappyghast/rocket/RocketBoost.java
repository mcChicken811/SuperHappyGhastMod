package io.github.mcchicken811.superhappyghast.rocket;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One rocket boost. The rockets point along the ghast's left and right faces, so one angle gives their direction: 0
 * is the way the ghast faces, positive is up, and 180 is backward. It is set when the boost starts and stays.
 *
 * @param startedAt the game time it started
 * @param duration how many ticks it lasts
 * @param angle the rockets' direction in degrees
 */
public record RocketBoost(long startedAt, int duration, float angle) {
    /** Synced to every client that sees the ghast, for pushing and drawing. */
    public static final StreamCodec<ByteBuf, RocketBoost> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.LONG, RocketBoost::startedAt,
            ByteBufCodecs.VAR_INT, RocketBoost::duration,
            ByteBufCodecs.FLOAT, RocketBoost::angle,
            RocketBoost::new);

    /**
     * Returns how long a boost lasts. Rockets with more gunpowder last longer, as on an elytra.
     *
     * @param flightDuration the rocket's flight duration, 1 to 3 for crafted ones
     * @return the ticks
     */
    public static int durationFor(int flightDuration) {
        return 10 * (2 + Math.max(0, flightDuration));
    }

    /**
     * Returns the direction a pilot asks for with their keys and where they look, as vanilla turns them into a hovering
     * ghast's movement. Looking up while flying ahead climbs, flying backward goes the opposite way, and the ascend and
     * descend keys add to that. Sideways keys don't count, because the rockets point along the left and right faces.
     * Without any of the other keys, it is the way the pilot looks.
     *
     * @param ahead 1 with the forward key held, -1 with the back key, 0 with neither or both
     * @param rise 1 with the ascend key held, -1 with the descend key, 0 with neither or both
     * @param pitch how far down the pilot looks, in degrees
     * @return the angle in degrees
     */
    public static float angleFor(int ahead, int rise, float pitch) {
        double down = Math.toRadians(pitch);
        // Vanilla flies backward at half the speed, and adds half the forward speed for rising.
        double drive = ahead < 0 ? -0.5 : ahead;
        double forward = drive * Math.cos(down);
        double up = drive * -Math.sin(down) + 0.5 * rise;
        return Math.hypot(forward, up) < 1.0E-3 ? -pitch : (float) Math.toDegrees(Math.atan2(up, forward));
    }

    /**
     * Returns whether the rockets are burning. Only for the server, whose clock started them. A client's clock can be
     * far off while the server lags, so clients count the ticks themselves.
     *
     * @param time the server's game time
     * @return true until the boost's duration is over
     */
    public boolean burning(long time) {
        return time - startedAt < duration;
    }
}
