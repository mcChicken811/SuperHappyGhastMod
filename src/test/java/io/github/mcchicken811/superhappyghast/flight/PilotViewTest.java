package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PilotViewTest {
    @Test
    void movesTowardAnother() {
        PilotView vanilla = new PilotView(0.0, 0.0, 8.0);
        PilotView goal = new PilotView(-4.0, 2.0, 20.0);
        assertEquals(vanilla, vanilla.toward(goal, 0.0));
        assertEquals(new PilotView(-2.0, 1.0, 14.0), vanilla.toward(goal, 0.5));
        assertEquals(goal, vanilla.toward(goal, 1.0));
    }
}
