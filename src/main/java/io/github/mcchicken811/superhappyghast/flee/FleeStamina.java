package io.github.mcchicken811.superhappyghast.flee;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A ghast's stamina for fleeing. Fleeing drains it, faster for thrust, boost and hard turns, and it refills slowly
 * afterwards.
 *
 * <p>It stores the level at a moment and works out the refill from the time passed, so it needs no update while the
 * ghast rests.
 *
 * @param level the stamina at {@code time}, from 0 to 1
 * @param time the game time of that level
 */
public record FleeStamina(double level, long time) {
    /** Full stamina. */
    public static final FleeStamina FULL = new FleeStamina(1.0, 0L);

    /** Least stamina that can start fleeing. */
    public static final double MIN_TO_START = 0.1;

    /** Ticks to refill from empty to full: a minute. */
    public static final int REFILL_TICKS = 1200;

    /** Stamina a straight cruise uses per tick, which empties it in 20 seconds. */
    public static final double CRUISE_COST = 1.0 / 400.0;

    /** Extra per tick for thrust or reverse. */
    public static final double THRUST_COST = 1.0 / 1200.0;

    /** Extra per tick for the boost. A straight boost empties the stamina in about 6 seconds. */
    public static final double BOOST_COST = 1.0 / 200.0;

    /** Extra per degree turned, in any axis. */
    public static final double TURN_COST = 1.0 / 2000.0;

    /** Saved with the ghast. */
    public static final Codec<FleeStamina> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("level").forGetter(FleeStamina::level),
            Codec.LONG.fieldOf("time").forGetter(FleeStamina::time)).apply(instance, FleeStamina::new));

    /** Synced to clients for the stamina bar. */
    public static final StreamCodec<ByteBuf, FleeStamina> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, FleeStamina::level,
            ByteBufCodecs.LONG, FleeStamina::time,
            FleeStamina::new);

    /**
     * Returns the stamina at a time, including the refill since the last change.
     *
     * @param now the game time
     * @return the stamina from 0 to 1
     */
    public double at(long now) {
        return Math.clamp(level + (double) Math.max(0L, now - time) / REFILL_TICKS, 0.0, 1.0);
    }

    /**
     * Returns the stamina after one tick of fleeing, which also stops it refilling for that tick.
     *
     * @param cost the tick's cost
     * @param now the game time
     * @return the new stamina
     */
    public FleeStamina spend(double cost, long now) {
        // Fleeing doesn't refill, so a tick since the last cost must not count as rest.
        double before = now - time <= 1 ? level : at(now);
        return new FleeStamina(Math.clamp(before - cost, 0.0, 1.0), now);
    }

    /**
     * Returns what a tick of fleeing costs.
     *
     * @param throttle the throttle, 0 when cruising
     * @param boost whether the boost is held
     * @param degreesTurned how far the ghast turned
     * @return the stamina used
     */
    public static double cost(int throttle, boolean boost, double degreesTurned) {
        return CRUISE_COST + (throttle != 0 || boost ? THRUST_COST : 0.0) + (boost ? BOOST_COST : 0.0)
                + degreesTurned * TURN_COST;
    }
}
