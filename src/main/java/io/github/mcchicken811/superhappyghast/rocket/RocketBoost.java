package io.github.mcchicken811.superhappyghast.rocket;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One rocket boost. The rockets turn in the plane of the ghast's left and right faces, so one angle gives their
 * direction: 0 is the way the ghast faces, positive is up, and 180 is backward.
 *
 * @param startedAt the game time it started
 * @param duration how many ticks it lasts
 * @param angle the rockets' direction in degrees
 */
public record RocketBoost(long startedAt, int duration, float angle) {
    /** Ticks the rockets take to appear, and to disappear at the end. */
    public static final int MOUNT_TICKS = 5;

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

    /**
     * Returns how far the rockets have come out, for drawing.
     *
     * @param elapsed the ticks since the boost started, with partial ticks
     * @param duration how many ticks it lasts
     * @return 0 to 1, rising at the start and falling at the end
     */
    public static double mounted(double elapsed, int duration) {
        return Math.clamp(Math.min(elapsed, duration - elapsed) / MOUNT_TICKS, 0.0, 1.0);
    }

    /**
     * Returns this boost with its rockets turned.
     *
     * @param newAngle the new direction in degrees
     * @return the boost
     */
    public RocketBoost turned(float newAngle) {
        return new RocketBoost(startedAt, duration, newAngle);
    }
}
