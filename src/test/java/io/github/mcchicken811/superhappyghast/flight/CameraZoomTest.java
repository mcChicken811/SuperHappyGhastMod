package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraZoomTest {
    private static final double USUAL = 20.0;

    @Test
    void scrollingZoomsWithinLimitsAndBack() {
        CameraZoom zoom = new CameraZoom();
        assertEquals(1.0, zoom.factor());
        zoom.scroll(3.0, USUAL);
        assertTrue(zoom.factor() < 0.75 && zoom.factor() > CameraZoom.NEAREST);
        zoom.scroll(-3.0, USUAL);
        assertEquals(1.0, zoom.factor(), 1.0E-9);
        zoom.scroll(1_000.0, USUAL);
        assertEquals(CameraZoom.NEAREST, zoom.factor());
        zoom.scroll(-1_000.0, USUAL);
        assertEquals(CameraZoom.FARTHEST, zoom.factor());
    }

    @Test
    void partsOfANotchAddUp() {
        CameraZoom notch = new CameraZoom();
        notch.scroll(1.0, USUAL);
        CameraZoom trackpad = new CameraZoom();
        for (int i = 0; i < 40; i++) {
            trackpad.scroll(0.025, USUAL);
        }
        assertEquals(notch.factor(), trackpad.factor(), 1.0E-9);
    }

    @Test
    void stopsWhereTheCameraGoesNoFurther() {
        CameraZoom zoom = new CameraZoom();
        zoom.scroll(-1_000.0, 50.0);
        assertEquals(PilotFraming.FARTHEST, 50.0 * zoom.factor(), 1.0E-9);
        // Scrolling in therefore shows at once.
        zoom.scroll(1.0, 50.0);
        assertTrue(50.0 * zoom.factor() < PilotFraming.FARTHEST - 5.0);
        // A build that is at the limit already can still be zoomed in on.
        CameraZoom full = new CameraZoom();
        full.scroll(-5.0, PilotFraming.FARTHEST);
        assertEquals(1.0, full.factor());
    }
}
