package io.github.mcchicken811.superhappyghast.shield;

import org.junit.jupiter.api.Test;

import static io.github.mcchicken811.superhappyghast.shield.ShieldGuard.COOLDOWN_TICKS;
import static io.github.mcchicken811.superhappyghast.shield.ShieldGuard.RAISE_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldGuardTest {
    private static final long NOW = 1_000L;

    @Test
    void startsLoweredAndOffCooldown() {
        assertEquals(0.0, ShieldGuard.LOWERED.progress(NOW));
        assertFalse(ShieldGuard.LOWERED.canBlock(NOW));
        assertEquals(-1.0, ShieldGuard.LOWERED.recoil(NOW, 0));
    }

    @Test
    void blocksOnlyOnceFullyRaised() {
        ShieldGuard raised = ShieldGuard.LOWERED.withRaised(true, NOW);
        assertEquals(0.0, raised.progress(NOW));
        assertEquals(0.6, raised.progress(NOW + 3), 1.0E-9);
        assertFalse(raised.canBlock(NOW + RAISE_TICKS - 1));
        assertTrue(raised.canBlock(NOW + RAISE_TICKS));
        assertSame(raised, raised.withRaised(true, NOW + 2));
    }

    @Test
    void turningBackMidwayKeepsThePosition() {
        ShieldGuard raising = ShieldGuard.LOWERED.withRaised(true, NOW);
        ShieldGuard lowering = raising.withRaised(false, NOW + 2);
        assertEquals(raising.progress(NOW + 2), lowering.progress(NOW + 2), 1.0E-9);
        assertEquals(0.0, lowering.progress(NOW + 4));
        assertFalse(lowering.canBlock(NOW + 10));
    }

    @Test
    void allShieldsShareTheCooldown() {
        ShieldGuard raised = ShieldGuard.LOWERED.withRaised(true, NOW);
        long hit = NOW + RAISE_TICKS;
        ShieldGuard blocked = raised.withBlock(hit, 4);
        assertFalse(blocked.canBlock(hit + COOLDOWN_TICKS - 1));
        assertTrue(blocked.canBlock(hit + COOLDOWN_TICKS));
        assertEquals(0.5, blocked.recoil(hit + ShieldGuard.DEFLECT_TICKS / 2.0, 4), 1.0E-9);
        assertEquals(-1.0, blocked.recoil(hit + 1, 5));
        assertEquals(-1.0, blocked.recoil(hit + ShieldGuard.DEFLECT_TICKS, 4));
    }
}
