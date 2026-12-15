package io.github.mcchicken811.superhappyghast.flee;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleeStaminaTest {
    private static int ticksToEmpty(int throttle, boolean boost, double turn) {
        FleeStamina stamina = new FleeStamina(1.0, 0L);
        int ticks = 0;
        while (stamina.level() > 1.0E-9) {
            ticks++;
            stamina = stamina.spend(FleeStamina.cost(throttle, boost, turn), ticks);
        }
        return ticks;
    }

    @Test
    void harderFlyingDrainsFaster() {
        int cruise = ticksToEmpty(0, false, 0.0);
        int thrust = ticksToEmpty(1, false, 0.0);
        int turning = ticksToEmpty(1, false, 3.0);
        int boost = ticksToEmpty(1, true, 0.0);
        int boostTurning = ticksToEmpty(1, true, 3.0);
        assertEquals(400, cruise);
        assertTrue(cruise > thrust && thrust > turning && turning > boost && boost > boostTurning,
                cruise + " " + thrust + " " + turning + " " + boost + " " + boostTurning);
    }

    @Test
    void refillsSlowlyFromWhereItWasLeft() {
        FleeStamina stamina = new FleeStamina(0.5, 1_000L).spend(0.1, 1_001L);
        assertEquals(0.4, stamina.at(1_001L), 1.0E-9);
        assertEquals(0.65, stamina.at(1_001L + FleeStamina.REFILL_TICKS / 4), 1.0E-9);
        assertEquals(1.0, stamina.at(1_001L + FleeStamina.REFILL_TICKS));
        // Fleeing again starts from the refilled level.
        long later = 1_001L + FleeStamina.REFILL_TICKS / 4;
        assertEquals(0.55, stamina.spend(0.1, later).level(), 1.0E-9);
    }

    @Test
    void neverGoesBelowEmptyAndSaves() {
        FleeStamina empty = new FleeStamina(0.05, 10L).spend(0.1, 11L);
        assertEquals(0.0, empty.level());
        var json = FleeStamina.CODEC.encodeStart(JsonOps.INSTANCE, empty).getOrThrow();
        assertEquals(empty, FleeStamina.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }
}
