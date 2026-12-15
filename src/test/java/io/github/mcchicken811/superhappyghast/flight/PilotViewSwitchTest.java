package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PilotViewSwitchTest {
    private final PilotViewSwitch<String> views = new PilotViewSwitch<>("back");

    @Test
    void restoresTheViewFromBeforePiloting() {
        assertNull(views.update(false, true, "front"));
        assertEquals("back", views.update(true, true, "front"));
        assertNull(views.update(true, true, "back"));
        // The pilot changes the view themselves. It stays, and isn't what they get back.
        assertNull(views.update(true, true, "first"));
        assertEquals("front", views.update(false, true, "first"));
        assertNull(views.update(false, true, "front"));
        assertEquals("back", views.update(true, true, "first"), "The next ride remembers the view at that time");
        assertEquals("first", views.update(false, true, "back"));
    }

    @Test
    void leavesTheViewAloneWhenTurnedOff() {
        assertNull(views.update(true, false, "first"));
        assertNull(views.update(false, false, "front"));
    }

    @Test
    void stillRestoresWhenTurnedOffMeanwhile() {
        assertEquals("back", views.update(true, true, "first"));
        assertEquals("first", views.update(false, false, "back"));
    }
}
