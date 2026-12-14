package io.github.mcchicken811.superhappyghast.charge;

import java.util.OptionalDouble;

/**
 * Charges while a control is held and releases the charge when it is let go, like a horse's jump bar.
 *
 * <p>The curve matches vanilla horse jumping: the charge rises by a tenth per tick, peaks at full after
 * {@value #FULL_CHARGE_TICKS} ticks, then sinks toward 0.8 the longer the control is held. After each release the
 * meter cools down. It ignores the control during the cooldown, so rapid presses release only small charges.
 *
 * <p>Call {@link #tick} once per game tick. The class has no game dependencies.
 */
public final class ChargeMeter implements ChargeIndicator {
    /** Ticks of holding that reach a full charge. */
    public static final int FULL_CHARGE_TICKS = 10;

    /** Default cooldown after a release, matching the delay vanilla applies after a horse jump. */
    public static final int DEFAULT_COOLDOWN_TICKS = 10;

    private final int cooldownTicks;
    private boolean held;
    private int heldTicks;
    private float charge;
    private int cooldown;

    /** Creates a meter with the {@linkplain #DEFAULT_COOLDOWN_TICKS default cooldown}. */
    public ChargeMeter() {
        this(DEFAULT_COOLDOWN_TICKS);
    }

    /**
     * Creates a meter with a custom cooldown.
     *
     * @param cooldownTicks ticks to wait after each release before charging again
     */
    public ChargeMeter(int cooldownTicks) {
        if (cooldownTicks < 0) {
            throw new IllegalArgumentException("Cooldown cannot be negative: " + cooldownTicks);
        }
        this.cooldownTicks = cooldownTicks;
    }

    /**
     * Returns the charge after holding a control for some ticks.
     *
     * @param ticks ticks held since the press
     * @return the charge from 0 to 1
     */
    public static float chargeAfter(int ticks) {
        if (ticks <= 0) {
            return 0.0F;
        }
        if (ticks < FULL_CHARGE_TICKS) {
            return ticks / (float) FULL_CHARGE_TICKS;
        }
        // Vanilla: 0.8 + 2 / (ticks - 9) * 0.1, which is 1 at the peak and approaches 0.8.
        return 0.8F + 0.2F / (ticks - (FULL_CHARGE_TICKS - 1));
    }

    /**
     * Advances the meter by one tick.
     *
     * @param down whether the control is held this tick
     * @return the released charge when the control was let go this tick, otherwise empty
     */
    public OptionalDouble tick(boolean down) {
        if (cooldown > 0) {
            cooldown--;
            // A control held through the cooldown starts a fresh charge afterwards.
            held = false;
            return OptionalDouble.empty();
        }
        if (down) {
            if (held) {
                heldTicks++;
                charge = chargeAfter(heldTicks);
            } else {
                held = true;
                heldTicks = 0;
                charge = 0.0F;
            }
            return OptionalDouble.empty();
        }
        if (held) {
            float released = charge;
            held = false;
            heldTicks = 0;
            charge = 0.0F;
            cooldown = cooldownTicks;
            return OptionalDouble.of(released);
        }
        return OptionalDouble.empty();
    }

    /** Drops any charge in progress without releasing it. A cooldown already running continues. */
    public void cancel() {
        held = false;
        heldTicks = 0;
        charge = 0.0F;
    }

    @Override
    public float charge() {
        return charge;
    }

    @Override
    public boolean coolingDown() {
        return cooldown > 0;
    }
}
