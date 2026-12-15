package io.github.mcchicken811.superhappyghast.flight;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlightStaminaTest {
    @Test
    void boostingEmptiesItInSixSeconds() {
        FlightStamina stamina = new FlightStamina(1.0, 0L);
        int ticks = 0;
        while (stamina.level() > 1.0E-9) {
            ticks++;
            stamina = stamina.boosted(ticks);
        }
        assertEquals(FlightStamina.BOOST_TICKS, ticks);
        assertEquals(0.0, stamina.boosted(ticks + 1).level(), 1.0E-9);
    }

    @Test
    void refillsSlowlyFromWhereItWasLeft() {
        double tick = 1.0 / FlightStamina.BOOST_TICKS;
        FlightStamina stamina = new FlightStamina(0.5, 1_000L).boosted(1_001L);
        assertEquals(0.5 - tick, stamina.at(1_001L), 1.0E-9);
        assertEquals(0.75 - tick, stamina.at(1_001L + FlightStamina.REFILL_TICKS / 4), 1.0E-9);
        assertEquals(1.0, stamina.at(1_001L + FlightStamina.REFILL_TICKS));
        // Boosting again starts from the refilled level.
        long later = 1_001L + FlightStamina.REFILL_TICKS / 4;
        assertEquals(0.75 - 2.0 * tick, stamina.boosted(later).level(), 1.0E-9);
    }

    @Test
    void saves() {
        FlightStamina stamina = new FlightStamina(0.25, 11L);
        var json = FlightStamina.CODEC.encodeStart(JsonOps.INSTANCE, stamina).getOrThrow();
        assertEquals(stamina, FlightStamina.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }
}
