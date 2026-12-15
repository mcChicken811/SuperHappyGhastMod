package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PilotViewTest {
    private static final double VANILLA = 8.0;

    @Test
    void standsFurtherBackAndHigherThanVanilla() {
        PilotView view = PilotView.of(4.0);
        assertTrue(view.back() > VANILLA && view.up() > 0.0, view.toString());
        assertEquals(new PilotView(view.back() * 2.0, view.up() * 2.0), PilotView.of(8.0), "It grows with the ghast");
    }

    @Test
    void movesThereFromVanillasPlace() {
        PilotView view = PilotView.of(4.0);
        assertEquals(new PilotView(VANILLA, 0.0), view.from(VANILLA, 0.0));
        assertEquals(new PilotView((VANILLA + view.back()) / 2.0, view.up() / 2.0), view.from(VANILLA, 0.5));
        assertEquals(view, view.from(VANILLA, 1.0));
    }
}
