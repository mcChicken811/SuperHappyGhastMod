package io.github.mcchicken811.superhappyghast.charge;

import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChargeMeterTest {
    private static final float EPSILON = 1.0E-6F;

    /** Holds for the given number of ticks after the press tick, then releases. */
    private static OptionalDouble holdAndRelease(ChargeMeter meter, int heldTicks) {
        meter.tick(true); // Press.
        for (int i = 0; i < heldTicks; i++) {
            assertTrue(meter.tick(true).isEmpty(), "Holding must not fire");
        }
        return meter.tick(false);
    }

    private static void idle(ChargeMeter meter, int ticks) {
        for (int i = 0; i < ticks; i++) {
            meter.tick(false);
        }
    }

    @Test
    void followsVanillaHorseCurve() {
        // Values from LocalPlayer's riding jump: ticks * 0.1 below 10, then 0.8 + 2 / (ticks - 9) * 0.1.
        assertEquals(0.0F, ChargeMeter.chargeAfter(0), EPSILON);
        assertEquals(0.5F, ChargeMeter.chargeAfter(5), EPSILON);
        assertEquals(0.9F, ChargeMeter.chargeAfter(9), EPSILON);
        assertEquals(1.0F, ChargeMeter.chargeAfter(10), EPSILON);
        assertEquals(0.9F, ChargeMeter.chargeAfter(11), EPSILON);
        assertEquals(0.8F + 0.2F / 31, ChargeMeter.chargeAfter(40), EPSILON);
    }

    @Test
    void releasesPeakChargeAndDrainsWhenHeldTooLong() {
        ChargeMeter meter = new ChargeMeter();
        assertEquals(1.0, holdAndRelease(meter, 10).orElseThrow(), EPSILON);
        idle(meter, ChargeMeter.DEFAULT_COOLDOWN_TICKS);
        assertEquals(0.8 + 0.2 / 31, holdAndRelease(meter, 40).orElseThrow(), EPSILON);
    }

    @Test
    void showsChargeWhileHeldAndCooldownAfterRelease() {
        ChargeMeter meter = new ChargeMeter();
        assertFalse(meter.active());
        meter.tick(true);
        meter.tick(true);
        meter.tick(true);
        assertEquals(0.2F, meter.charge(), EPSILON);
        assertTrue(meter.active());
        assertTrue(meter.tick(false).isPresent());
        assertEquals(0.0F, meter.charge(), EPSILON);
        assertTrue(meter.coolingDown());
        idle(meter, ChargeMeter.DEFAULT_COOLDOWN_TICKS);
        assertFalse(meter.coolingDown());
        assertFalse(meter.active());
    }

    @Test
    void spammingDuringCooldownDelaysTheNextCharge() {
        ChargeMeter meter = new ChargeMeter();
        assertEquals(0.1, holdAndRelease(meter, 1).orElseThrow(), EPSILON);
        // Taps during the cooldown are ignored rather than starting a new charge.
        for (int i = 0; i < ChargeMeter.DEFAULT_COOLDOWN_TICKS; i++) {
            assertTrue(meter.tick(i % 2 == 0).isEmpty(), "No shot during the cooldown");
        }
        assertFalse(meter.coolingDown());
        assertEquals(0.1, holdAndRelease(meter, 1).orElseThrow(), EPSILON);
    }

    @Test
    void controlHeldThroughCooldownStartsFreshCharge() {
        ChargeMeter meter = new ChargeMeter();
        holdAndRelease(meter, 10);
        for (int i = 0; i < ChargeMeter.DEFAULT_COOLDOWN_TICKS; i++) {
            meter.tick(true);
        }
        meter.tick(true); // Counts as the press.
        meter.tick(true);
        assertEquals(0.1F, meter.charge(), EPSILON);
    }

    @Test
    void instantTapReleasesNoCharge() {
        ChargeMeter meter = new ChargeMeter();
        assertEquals(0.0, holdAndRelease(meter, 0).orElseThrow(), EPSILON);
    }

    @Test
    void cancelDropsChargeWithoutFiring() {
        ChargeMeter meter = new ChargeMeter();
        meter.tick(true);
        meter.tick(true);
        meter.cancel();
        assertTrue(meter.tick(false).isEmpty());
        assertFalse(meter.coolingDown());
    }
}
