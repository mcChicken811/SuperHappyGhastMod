package io.github.mcchicken811.superhappyghast.shield;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How much more a ghast's raised shields can take from axes, and from anything else that disables a player's shield,
 * before they break. All its shields share it.
 *
 * <p>Each such strike takes a fifth. Once no shield has been hit for {@value #REST_TICKS} ticks, it refills. At nothing
 * left the shields break: they can't be raised for as long as vanilla would disable a player's shield, and are whole again
 * afterwards.
 *
 * <p>It stores the level at the last hit and works out the rest from the time passed, so it needs no update in between.
 *
 * @param level the health just after the last hit, from 0 to 1
 * @param hitAt the game time of that hit
 * @param brokenTicks how long the shields stay broken from then, or 0 if they held
 */
public record ShieldHealth(double level, long hitAt, int brokenTicks) {
    /** Share of the full health that one strike takes. */
    public static final double STRIKE = 0.2;

    /** Ticks without a hit before the health refills: 6 seconds. */
    public static final int REST_TICKS = 120;

    /** Ticks to refill from nothing to full: a second for each strike. */
    public static final int REFILL_TICKS = 100;

    // Five strikes must break full health despite rounding.
    private static final double NOTHING = 1.0E-6;

    /** Never hit. */
    public static final ShieldHealth FULL = new ShieldHealth(1.0, 0L, 0);

    /** Synced to clients for the pilot's bar. */
    public static final StreamCodec<ByteBuf, ShieldHealth> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, ShieldHealth::level,
            ByteBufCodecs.LONG, ShieldHealth::hitAt,
            ByteBufCodecs.VAR_INT, ShieldHealth::brokenTicks,
            ShieldHealth::new);

    /**
     * Returns the health at a time. While the shields are broken it rises from nothing to full, so it shows how soon they
     * are back.
     *
     * @param now the game time
     * @return the health from 0 to 1
     */
    public double at(long now) {
        long since = Math.max(0L, now - hitAt);
        double refilled = brokenTicks > 0 ? (double) since / brokenTicks
                : level + (double) Math.max(0L, since - REST_TICKS) / REFILL_TICKS;
        return Math.clamp(refilled, 0.0, 1.0);
    }

    /**
     * Returns whether the shields are broken.
     *
     * @param now the game time
     * @return true until they can be raised again
     */
    public boolean broken(long now) {
        return brokenTicks > 0 && now - hitAt < brokenTicks;
    }

    /**
     * Records a hit that takes no health, which puts off the refill.
     *
     * @param now the game time
     * @return the new state
     */
    public ShieldHealth hit(long now) {
        return broken(now) ? this : new ShieldHealth(at(now), now, 0);
    }

    /**
     * Records a strike that would disable a player's shield.
     *
     * @param now the game time
     * @param disabledTicks how long it would disable a player's shield
     * @return the new state, broken if nothing is left
     */
    public ShieldHealth struck(long now, int disabledTicks) {
        if (broken(now)) {
            return this;
        }
        double left = at(now) - STRIKE;
        return left > NOTHING ? new ShieldHealth(left, now, 0) : new ShieldHealth(0.0, now, disabledTicks);
    }
}
