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
     * Returns the direction of a movement along the ghast's sides: its projection onto the left and right faces.
     *
     * @param up the movement along the body's up direction
     * @param forward the movement toward its face
     * @return the angle in degrees
     */
    public static float angleOf(double up, double forward) {
        return (float) Math.toDegrees(Math.atan2(up, forward));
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
