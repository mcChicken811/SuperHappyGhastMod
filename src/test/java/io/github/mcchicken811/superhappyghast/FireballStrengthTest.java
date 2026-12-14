package io.github.mcchicken811.superhappyghast;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FireballStrengthTest {
    @Test
    void ghastShotsScaleFromWeakestToStrongest() {
        assertEquals(GhastFireballs.WEAKEST, GhastFireballs.strengthFor(0.0F));
        assertEquals(GhastFireballs.STRONGEST, GhastFireballs.strengthFor(1.0F));
        assertEquals(GhastFireballs.STRONGEST, GhastFireballs.strengthFor(2.0F), "Charge is clamped");

        FireballStrength half = GhastFireballs.strengthFor(0.5F);
        assertEquals(1.25F, half.size(), 1.0E-6F);
        assertEquals(6.5F, half.impactDamage(), 1.0E-6F);
        assertEquals(1.5F, half.explosionPower(), 1.0E-6F);
    }

    @Test
    void weakestShotBarelyHurtsAndStrongestBeatsVanilla() {
        assertTrue(GhastFireballs.WEAKEST.impactDamage() <= 1.0F);
        assertEquals(0.0F, GhastFireballs.WEAKEST.explosionPower());
        FireballStrength vanilla = FireballStrength.VANILLA;
        FireballStrength strongest = GhastFireballs.STRONGEST;
        assertTrue(strongest.size() > vanilla.size() && strongest.impactDamage() > vanilla.impactDamage()
                && strongest.explosionPower() > vanilla.explosionPower());
    }

    @Test
    void rejectsImpossibleStrengths() {
        assertThrows(IllegalArgumentException.class, () -> new FireballStrength(0.0F, 1.0F, 1.0F));
        assertThrows(IllegalArgumentException.class, () -> new FireballStrength(1.0F, -1.0F, 1.0F));
        assertThrows(IllegalArgumentException.class, () -> new FireballStrength(1.0F, 1.0F, Float.NaN));
    }
}
