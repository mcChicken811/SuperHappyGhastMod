package io.github.mcchicken811.superhappyghast.flight;

import io.github.mcchicken811.superhappyghast.flight.PilotFraming.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PilotFramingTest {
    private static final double WIDE = 16.0 / 9.0;
    private static final double HUD = 1.0 / 6.0;
    private static final double EPSILON = 1.0E-9;

    /** Boxes around the pilot's eyes, as right, up and back: the ghast's body, and a build from its top at y = -1.2. */
    private static List<double[]> ghast(double... build) {
        List<double[]> boxes = new ArrayList<>();
        boxes.add(new double[] {-2.0, 2.0, -5.2, -1.2, -0.5, 3.5});
        if (build.length > 0) {
            boxes.add(build);
        }
        return boxes;
    }

    private static PilotFraming framing(double fov, double aspect, List<double[]> boxes) {
        PilotFraming framing = new PilotFraming(fov, aspect, HUD);
        for (double[] box : boxes) {
            for (int i = 0; i < 8; i++) {
                framing.add(box[i & 1], box[2 + (i >> 1 & 1)], box[4 + (i >> 2 & 1)]);
            }
        }
        return framing;
    }

    /** Checks that every corner is on screen above the hotbar, on its side of the free middle. */
    private static void assertFits(double fov, double aspect, List<double[]> boxes, Side side, PilotView view) {
        double half = Math.tan(Math.toRadians(fov) / 2.0);
        for (double[] box : boxes) {
            for (int i = 0; i < 8; i++) {
                double depth = (view.back() - box[4 + (i >> 2 & 1)]) * half;
                double x = (box[i & 1] - view.right()) / depth;
                double y = (box[2 + (i >> 1 & 1)] - view.up()) / depth;
                String at = side + " " + view + " puts a corner at " + x + ", " + y;
                assertTrue(Math.abs(x) <= aspect && y <= 1.0 && y >= -1.0 + 2.0 * HUD - EPSILON, at);
                assertTrue(switch (side) {
                    case BELOW -> y <= -PilotFraming.CLEAR + EPSILON;
                    case LEFT -> x <= -PilotFraming.CLEAR + EPSILON;
                    case RIGHT -> x >= PilotFraming.CLEAR - EPSILON;
                }, at);
            }
        }
    }

    private static double usual(double fov, double aspect) {
        return framing(fov, aspect, ghast()).distance(Side.BELOW);
    }

    private static Side check(double fov, double aspect, List<double[]> boxes) {
        PilotFraming framing = framing(fov, aspect, boxes);
        double usual = usual(fov, aspect);
        Side side = framing.choose(Side.BELOW, usual);
        double distance = Math.max(usual, framing.distance(side));
        assertTrue(distance < PilotFraming.FARTHEST, "It should fit, but takes " + distance);
        assertFits(fov, aspect, boxes, side, framing.view(side, usual));
        return side;
    }

    @Test
    void aBareGhastFitsBelowTheCrosshair() {
        for (double fov : new double[] {50.0, 70.0, 90.0, 110.0}) {
            for (double aspect : new double[] {1.0, WIDE, 21.0 / 9.0}) {
                assertEquals(Side.BELOW, check(fov, aspect, ghast()));
            }
        }
        double usual = usual(70.0, WIDE);
        assertTrue(usual > 15.0 && usual < 22.0, "About 18 blocks looked right, not " + usual);
    }

    @Test
    void buildsTakeTheCameraFurtherBackOrBeside() {
        double bare = usual(70.0, WIDE);
        List<double[]> house = ghast(-2.0, 2.0, -1.2, 1.8, -0.5, 3.5);
        for (double fov : new double[] {50.0, 70.0, 110.0}) {
            assertEquals(Side.BELOW, check(fov, WIDE, house));
        }
        assertTrue(framing(70.0, WIDE, house).distance(Side.BELOW) > bare);
        // A tower goes beside the crosshair, a long plank and a hanging chain too if below would be far away.
        assertTrue(check(70.0, WIDE, ghast(-1.0, 0.0, -1.2, 18.8, 2.5, 3.5)) != Side.BELOW);
        check(70.0, WIDE, ghast(-2.0, 22.0, -1.2, -0.2, 0.5, 1.5));
        check(70.0, WIDE, ghast(-3.0, -2.0, -25.2, -1.2, 0.5, 1.5));
        check(70.0, WIDE, ghast(-1.0, 0.0, -1.2, -0.2, -24.5, -0.5));
    }

    @Test
    void theNearerSideIsChosenAndKept() {
        // With the tower to the left of the ghast, the camera moves less if both are left of the crosshair.
        List<double[]> left = ghast(-12.0, -11.0, -1.2, 24.8, 0.5, 1.5);
        List<double[]> right = ghast(11.0, 12.0, -1.2, 24.8, 0.5, 1.5);
        assertEquals(Side.LEFT, framing(70.0, WIDE, left).choose(Side.BELOW, usual(70.0, WIDE)));
        assertEquals(Side.RIGHT, framing(70.0, WIDE, right).choose(Side.BELOW, usual(70.0, WIDE)));
        List<double[]> middle = ghast(-0.5, 0.5, -1.2, 24.8, 1.0, 2.0);
        assertEquals(Side.LEFT, framing(70.0, WIDE, middle).choose(Side.LEFT, usual(70.0, WIDE)));
        assertEquals(Side.RIGHT, framing(70.0, WIDE, middle).choose(Side.RIGHT, usual(70.0, WIDE)));
    }

    @Test
    void growingAndShrinkingDoesntFlicker() {
        Side side = Side.BELOW;
        int changes = 0;
        for (double wave = 0.0; wave < 20.0; wave += 0.1) {
            double height = 8.0 + Math.sin(wave) * 0.3;
            Side next = framing(70.0, WIDE, ghast(-0.5, 0.5, -1.2, height, 1.0, 2.0)).choose(side, usual(70.0, WIDE));
            changes += next == side ? 0 : 1;
            side = next;
        }
        assertTrue(changes <= 1, "It changed sides " + changes + " times");
    }

    @Test
    void whenNothingFitsTheMiddleStaysFreeAndTheGhastStaysInView() {
        // Fifty blocks up through a narrow field of view.
        List<double[]> tower = ghast(-0.5, 0.5, -1.2, 48.8, 1.0, 2.0);
        PilotFraming framing = framing(30.0, WIDE, tower);
        Side side = framing.choose(Side.BELOW, usual(30.0, WIDE));
        PilotView view = framing.view(side, 0.0);
        assertEquals(PilotFraming.FARTHEST, view.back());
        assertTrue(side != Side.BELOW);
        assertFits(30.0, WIDE, ghast(), side, view);
    }

    @Test
    void zoomingKeepsTheMiddleFreeAndThePilotInPlace() {
        Map<Side, List<double[]>> builds = Map.of(Side.BELOW, ghast(), Side.LEFT,
                ghast(-12.0, -11.0, -1.2, 24.8, 0.5, 1.5), Side.RIGHT, ghast(11.0, 12.0, -1.2, 24.8, 0.5, 1.5));
        double half = Math.tan(Math.toRadians(35.0));
        builds.forEach((side, boxes) -> {
            PilotFraming framing = framing(70.0, WIDE, boxes);
            PilotView fitting = framing.view(side, usual(70.0, WIDE));
            assertEquals(fitting, framing.zoomed(side, fitting, 1.0));
            for (double zoom : new double[] {CameraZoom.NEAREST, 0.6, 1.5, CameraZoom.FARTHEST}) {
                PilotView view = framing.zoomed(side, fitting, zoom);
                String at = side + " at " + zoom + ": " + view;
                assertEquals(Math.min(fitting.back() * zoom, PilotFraming.FARTHEST), view.back(), EPSILON, at);
                // The eyes are the origin. Up or across, whichever the free middle doesn't decide, they stay put.
                boolean below = side == Side.BELOW;
                assertEquals(below ? fitting.right() / fitting.back() : fitting.up() / fitting.back(),
                        below ? view.right() / view.back() : view.up() / view.back(), EPSILON, at);
                double eyes = (below ? -view.up() : -view.right()) / view.back() / half;
                assertTrue(Math.abs(eyes) < 1.0, at + " leaves the pilot at " + eyes);
                if (zoom > 1.0) {
                    assertFits(70.0, WIDE, boxes, side, view);
                } else {
                    // Corners behind the camera aren't on screen at all.
                    for (double[] box : boxes) {
                        double depth = (view.back() - box[5]) * half;
                        double top = (box[3] - view.up()) / depth;
                        assertTrue(depth < 0.0 || !below || top <= -PilotFraming.CLEAR + EPSILON, at);
                    }
                }
            }
        });
    }

    @Test
    void inFlyModeTheMiddleOfEverythingIsInTheMiddleOfTheScreen() {
        List<double[]> tower = ghast(-1.0, 0.0, -1.2, 18.8, 2.5, 3.5);
        List<double[]> plank = ghast(-2.0, 22.0, -1.2, -0.2, 0.5, 1.5);
        List<double[]> tail = ghast(-1.0, 0.0, -1.2, -0.2, 3.5, 18.5);
        for (List<double[]> boxes : List.of(ghast(), tower, plank, tail)) {
            for (double fov : new double[] {50.0, 70.0, 110.0}) {
                for (double aspect : new double[] {1.0, WIDE}) {
                    double x = middle(boxes, 0);
                    double y = middle(boxes, 2);
                    PilotFraming framing = framing(fov, aspect, boxes);
                    double back = framing.distanceAround(x, y);
                    PilotView view = framing.centred(x, y, back);
                    assertEquals(new PilotView(x, y, back), view);
                    double half = Math.tan(Math.toRadians(fov) / 2.0);
                    for (double[] box : boxes) {
                        for (int i = 0; i < 8; i++) {
                            double depth = (back - box[4 + (i >> 2 & 1)]) * half;
                            double right = (box[i & 1] - x) / depth;
                            double up = (box[2 + (i >> 1 & 1)] - y) / depth;
                            assertTrue(depth > 0.0 && Math.abs(right) <= aspect && up <= 1.0
                                    && up >= -1.0 + 2.0 * HUD - EPSILON, view + " puts a corner at " + right + ", " + up);
                        }
                    }
                    // Zooming in stops short of the build, and zooming out at the limit.
                    assertTrue(framing.centred(x, y, 0.0).back() > nearest(boxes) + 1.0);
                    assertEquals(PilotFraming.FARTHEST, framing.centred(x, y, 1_000.0).back());
                }
            }
        }
    }

    private static double middle(List<double[]> boxes, int axis) {
        return (boxes.stream().mapToDouble(box -> box[axis]).min().orElseThrow()
                + boxes.stream().mapToDouble(box -> box[axis + 1]).max().orElseThrow()) / 2.0;
    }

    private static double nearest(List<double[]> boxes) {
        return boxes.stream().mapToDouble(box -> box[5]).max().orElseThrow();
    }
}
