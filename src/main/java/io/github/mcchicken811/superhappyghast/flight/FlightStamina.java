package io.github.mcchicken811.superhappyghast.flight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A ghast's stamina for boosting in fly mode. Boosting drains it, and it refills slowly the rest of the time.
 *
 * <p>It stores the level at a moment and works out the refill from the time passed, so it needs no update while the
 * ghast isn't boosting.
 *
 * @param level the stamina at {@code time}, from 0 to 1
 * @param time the game time of that level
 */
public record FlightStamina(double level, long time) {
    /** Full stamina. */
    public static final FlightStamina FULL = new FlightStamina(1.0, 0L);

    /** Stamina needed to boost again after running out. */
    public static final double MIN_TO_RECOVER = 0.1;

    /** Ticks to refill from empty to full: a minute. */
    public static final int REFILL_TICKS = 1200;

    /** Ticks of boosting that empty full stamina: 6 seconds. */
    public static final int BOOST_TICKS = 120;

    /** Saved with the ghast. */
    public static final Codec<FlightStamina> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("level").forGetter(FlightStamina::level),
            Codec.LONG.fieldOf("time").forGetter(FlightStamina::time)).apply(instance, FlightStamina::new));

    /** Synced to clients for the stamina bar. */
    public static final StreamCodec<ByteBuf, FlightStamina> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, FlightStamina::level,
            ByteBufCodecs.LONG, FlightStamina::time,
            FlightStamina::new);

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
     * Returns the stamina after one tick of boosting, which also stops it refilling for that tick.
     *
     * @param now the game time
     * @return the new stamina
     */
    public FlightStamina boosted(long now) {
        // A tick since the last boosted one must not count as rest.
        double before = now - time <= 1 ? level : at(now);
        return new FlightStamina(Math.clamp(before - 1.0 / BOOST_TICKS, 0.0, 1.0), now);
    }
}
