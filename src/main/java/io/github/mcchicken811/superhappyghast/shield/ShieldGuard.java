package io.github.mcchicken811.superhappyghast.shield;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Whether a ghast's shields are raised, how far through raising or lowering they are, and the last deflection.
 *
 * <p>Times are game ticks. Raising takes {@value #RAISE_TICKS} ticks, vanilla's shield block delay, and the shields
 * deflect only once fully raised. After each deflection all shields share a {@value #COOLDOWN_TICKS}-tick cooldown.
 *
 * @param raised whether the pilot is holding the shields up
 * @param changedAt when the shields would have started moving from fully lowered or raised to reach their position
 * @param blockedAt when a shield last deflected a projectile
 * @param blockedSlot the slot of that shield, or -1
 */
public record ShieldGuard(boolean raised, long changedAt, long blockedAt, int blockedSlot) {
    /** Ticks to raise or lower the shields fully, matching vanilla's 0.25-second shield block delay. */
    public static final int RAISE_TICKS = 5;

    /** Ticks after a deflection before any shield can deflect again. */
    public static final int COOLDOWN_TICKS = 5;

    /** Ticks the deflecting shield recoils for. */
    public static final int DEFLECT_TICKS = 6;

    // Far enough in the past that the shields are fully lowered and off cooldown, without overflowing.
    private static final long LONG_AGO = Long.MIN_VALUE / 4;

    /** Shields down, never used. */
    public static final ShieldGuard LOWERED = new ShieldGuard(false, LONG_AGO, LONG_AGO, -1);

    /** Synced to every client that sees the ghast, for drawing. */
    public static final StreamCodec<ByteBuf, ShieldGuard> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ShieldGuard::raised,
            ByteBufCodecs.LONG, ShieldGuard::changedAt,
            ByteBufCodecs.LONG, ShieldGuard::blockedAt,
            ByteBufCodecs.VAR_INT, ShieldGuard::blockedSlot,
            ShieldGuard::new);

    /**
     * Returns how far the shields are raised.
     *
     * @param time the game time, with partial ticks for drawing
     * @return 0 when lowered, 1 when fully raised
     */
    public double progress(double time) {
        double moved = Math.clamp((time - changedAt) / RAISE_TICKS, 0.0, 1.0);
        return raised ? moved : 1.0 - moved;
    }

    /**
     * Starts raising or lowering from the current position, so a quick tap turns back smoothly.
     *
     * @param raise whether to raise
     * @param time the game time
     * @return the new state, or this one if nothing changes
     */
    public ShieldGuard withRaised(boolean raise, long time) {
        if (raise == raised) {
            return this;
        }
        double progress = progress(time);
        long start = time - Math.round((raise ? progress : 1.0 - progress) * RAISE_TICKS);
        return new ShieldGuard(raise, start, blockedAt, blockedSlot);
    }

    /**
     * Returns whether the shields can deflect a projectile now.
     *
     * @param time the game time
     * @return true if fully raised and off cooldown
     */
    public boolean canBlock(long time) {
        return raised && progress(time) >= 1.0 && time - blockedAt >= COOLDOWN_TICKS;
    }

    /**
     * Records a deflection, which starts the shared cooldown.
     *
     * @param time the game time
     * @param slot the deflecting shield's slot
     * @return the new state
     */
    public ShieldGuard withBlock(long time, int slot) {
        return new ShieldGuard(raised, changedAt, time, slot);
    }

    /**
     * Returns how far a shield is through its deflection recoil.
     *
     * @param time the game time, with partial ticks
     * @param slot the shield's slot
     * @return 0 to 1 while that shield recoils, otherwise -1
     */
    public double recoil(double time, int slot) {
        double elapsed = (time - blockedAt) / DEFLECT_TICKS;
        return slot == blockedSlot && elapsed >= 0.0 && elapsed < 1.0 ? elapsed : -1.0;
    }
}
