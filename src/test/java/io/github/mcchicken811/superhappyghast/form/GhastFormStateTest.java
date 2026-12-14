package io.github.mcchicken811.superhappyghast.form;

import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.github.mcchicken811.superhappyghast.form.GhastFormState.FEEDS_TO_TRANSFORM;
import static io.github.mcchicken811.superhappyghast.form.GhastFormState.TRANSFORM_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GhastFormStateTest {
    @BeforeAll
    static void bootstrapRegistries() {
        // GhastForm refers to vanilla items, which need the registries.
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static GhastFormState feed(GhastFormState state, GhastForm food, int times, long time) {
        for (int i = 0; i < times; i++) {
            state = state.fed(food, time);
        }
        return state;
    }

    @Test
    void sixtyFourInARowStartsTransformation() {
        GhastFormState almost = feed(GhastFormState.DEFAULT, GhastForm.BONE, FEEDS_TO_TRANSFORM - 1, 100);
        assertFalse(almost.transforming());
        assertEquals(FEEDS_TO_TRANSFORM - 1, almost.streak());
        assertEquals((FEEDS_TO_TRANSFORM - 1) / (float) FEEDS_TO_TRANSFORM, almost.streakProgress(), 1.0E-6F);

        GhastFormState started = almost.fed(GhastForm.BONE, 100);
        assertTrue(started.transforming());
        assertEquals(GhastForm.NORMAL, started.form(), "The form changes halfway through, not at once");
        assertEquals(GhastForm.BONE, started.transformTo());
        assertEquals(0, started.streak());
        assertFalse(started.accepts(GhastForm.DRAGON), "No feeding while transforming");
    }

    @Test
    void differentFoodRestartsStreak() {
        GhastFormState state = feed(GhastFormState.DEFAULT, GhastForm.BONE, 40, 0);
        state = state.fed(GhastForm.DRAGON, 0);
        assertEquals(GhastForm.DRAGON, state.streakForm());
        assertEquals(1, state.streak());
        assertEquals(0, state.streakBroken().streak());
    }

    @Test
    void refusesFoodForCurrentForm() {
        assertFalse(GhastFormState.DEFAULT.accepts(GhastForm.NORMAL));
        assertTrue(GhastFormState.DEFAULT.accepts(GhastForm.BONE));
    }

    @Test
    void formChangesHalfwayAndTurnCompletes() {
        long start = 1000;
        GhastFormState state = feed(GhastFormState.DEFAULT, GhastForm.DRAGON, FEEDS_TO_TRANSFORM, start);
        assertEquals(0.0F, state.spinDegrees(start, 0.0F), 1.0E-4F);
        assertEquals(180.0F, state.spinDegrees(start + TRANSFORM_TICKS / 2, 0.0F), 1.0E-3F);

        GhastFormState beforeHalf = state.advancedTo(start + TRANSFORM_TICKS / 2 - 1);
        assertEquals(GhastForm.NORMAL, beforeHalf.form());
        GhastFormState half = state.advancedTo(start + TRANSFORM_TICKS / 2);
        assertEquals(GhastForm.DRAGON, half.form());
        assertTrue(half.transforming());
        GhastFormState done = half.advancedTo(start + TRANSFORM_TICKS);
        assertEquals(GhastForm.DRAGON, done.form());
        assertFalse(done.transforming());
        assertEquals(0.0F, done.spinDegrees(start + TRANSFORM_TICKS, 0.0F));
    }

    @Test
    void savesAndLoads() {
        GhastFormState state = feed(GhastFormState.DEFAULT, GhastForm.BONE, 12, 5);
        var json = GhastFormState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        assertEquals(state, GhastFormState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }
}
