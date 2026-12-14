package io.github.mcchicken811.superhappyghast.form;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.github.mcchicken811.superhappyghast.form.RideHistory.TICKS_PER_MINUTE;
import static io.github.mcchicken811.superhappyghast.form.RideHistory.WINDOW_MINUTES;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RideHistoryTest {
    private static final UUID ALEX = new UUID(1, 1);
    private static final UUID SAM = new UUID(2, 2);

    @Test
    void countsOnlyTheLastTwentyMinutes() {
        RideHistory history = new RideHistory();
        long now = 100L * TICKS_PER_MINUTE;
        long tooOld = now - (long) WINDOW_MINUTES * TICKS_PER_MINUTE;
        for (int i = 0; i < 50; i++) {
            history.record(ALEX, tooOld);
        }
        for (int i = 0; i < 30; i++) {
            history.record(ALEX, now - (long) (WINDOW_MINUTES - 1) * TICKS_PER_MINUTE);
        }
        for (int i = 0; i < 10; i++) {
            history.record(ALEX, now);
        }
        assertEquals(40, history.recentTicks(ALEX, now));
        assertEquals(10, history.recentTicks(ALEX, now + (long) (WINDOW_MINUTES - 1) * TICKS_PER_MINUTE));
        assertEquals(0, history.recentTicks(SAM, now));
    }

    @Test
    void savesAndLoads() {
        RideHistory history = new RideHistory();
        history.record(ALEX, 5000);
        history.record(SAM, 5000);
        history.record(SAM, 5001);
        var json = RideHistory.CODEC.encodeStart(JsonOps.INSTANCE, history).getOrThrow();
        RideHistory loaded = RideHistory.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(1, loaded.recentTicks(ALEX, 5001));
        assertEquals(2, loaded.recentTicks(SAM, 5001));
    }
}
