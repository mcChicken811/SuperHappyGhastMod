package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrosshairPixelsTest {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 300;

    /** Draws the pixels and fails if any is drawn twice, which would restore its colour. */
    private static boolean[][] draw(CrosshairPixels pixels) {
        boolean[][] drawn = new boolean[HEIGHT][WIDTH];
        pixels.forEachRun((row, from, to) -> {
            assertTrue(from < to, "An empty run in row " + row);
            for (int column = from; column < to; column++) {
                assertFalse(drawn[row][column], "Drawn twice");
                drawn[row][column] = true;
            }
        });
        return drawn;
    }

    private static double distance(int column, int row, double x, double y) {
        return Math.hypot(column + 0.5 - x, row + 0.5 - y);
    }

    /** How many pixels can be reached from a point without crossing the drawn ones, stepping across edges only. */
    private static int enclosed(boolean[][] drawn, int x, int y) {
        boolean[][] seen = new boolean[HEIGHT][WIDTH];
        int[] queue = new int[WIDTH * HEIGHT];
        int size = 1;
        queue[0] = y * WIDTH + x;
        seen[y][x] = true;
        for (int i = 0; i < size; i++) {
            int row = queue[i] / WIDTH;
            int column = queue[i] % WIDTH;
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nextRow = row + step[1];
                int nextColumn = column + step[0];
                if (nextRow >= 0 && nextRow < HEIGHT && nextColumn >= 0 && nextColumn < WIDTH
                        && !drawn[nextRow][nextColumn] && !seen[nextRow][nextColumn]) {
                    seen[nextRow][nextColumn] = true;
                    queue[size++] = nextRow * WIDTH + nextColumn;
                }
            }
        }
        return size;
    }

    @Test
    void ringsAreClosedRoundAndSymmetricalAtAnySize() {
        for (int thickness = 1; thickness <= 5; thickness++) {
            for (int step = 24; step < 480; step += 3) {
                // Quarters put some pixels exactly on the edge, and the tiny error is like one from real sizes.
                double radius = step / 4.0 + 1.0E-14;
                CrosshairPixels pixels = new CrosshairPixels(WIDTH, HEIGHT, thickness);
                double x = pixels.snap(200.0 + radius % 1.0);
                double y = pixels.snap(150.0 + radius % 0.7);
                pixels.ring(x, y, radius);
                boolean[][] drawn = draw(pixels);
                for (int row = 0; row < HEIGHT; row++) {
                    for (int column = 0; column < WIDTH; column++) {
                        double off = Math.abs(distance(column, row, x, y) - radius) - thickness / 2.0;
                        // The radius is rounded to a 64th.
                        assertTrue(Math.abs(off) < 0.01 || drawn[row][column] == off < 0.0, "Wrong shape");
                        int mirrored = (int) Math.round(2.0 * x) - 1 - column;
                        if (mirrored >= 0 && mirrored < WIDTH) {
                            assertEquals(drawn[row][column], drawn[row][mirrored], "Not symmetrical");
                        }
                    }
                }
                assertTrue(enclosed(drawn, (int) x, (int) y) < Math.PI * radius * radius + 1.0,
                        "A hole in the ring of radius " + radius + " and thickness " + thickness);
            }
        }
    }

    @Test
    void linesHaveNoHolesAtAnyAngle() {
        for (int thickness = 1; thickness <= 4; thickness++) {
            for (int degrees = 0; degrees < 360; degrees++) {
                double x = 200.0 + 90.0 * Math.cos(Math.toRadians(degrees));
                double y = 150.0 + 90.0 * Math.sin(Math.toRadians(degrees));
                CrosshairPixels pixels = new CrosshairPixels(WIDTH, HEIGHT, thickness);
                pixels.line(200.0, 150.0, x, y);
                boolean[][] drawn = draw(pixels);
                boolean flat = Math.abs(x - 200.0) >= Math.abs(y - 150.0);
                // Every column it passes has a pixel, or every row if it is steep.
                for (int step = 2; step < 60; step++) {
                    double along = flat ? Math.signum(x - 200.0) * step : Math.signum(y - 150.0) * step;
                    int crossed = 0;
                    for (int across = 50; across < 300; across++) {
                        crossed += (flat ? drawn[across][(int) Math.floor(200.0 + along)]
                                : drawn[(int) Math.floor(150.0 + along)][across]) ? 1 : 0;
                    }
                    assertTrue(crossed >= thickness && crossed <= thickness * 1.5 + 1.0,
                            crossed + " pixels across at " + degrees + " degrees, thickness " + thickness);
                }
            }
        }
    }

    @Test
    void crossesAreSymmetricalWhereverTheyAre() {
        for (int thickness = 1; thickness <= 4; thickness++) {
            for (double at = 100.0; at < 102.0; at += 0.13) {
                CrosshairPixels pixels = new CrosshairPixels(WIDTH, HEIGHT, thickness);
                pixels.cross(at, at + 0.4, 2.0, 6);
                boolean[][] drawn = draw(pixels);
                int x2 = (int) Math.round(2.0 * pixels.snap(at));
                int y2 = (int) Math.round(2.0 * pixels.snap(at + 0.4));
                int total = 0;
                for (int row = 80; row < 120; row++) {
                    for (int column = 80; column < 120; column++) {
                        total += drawn[row][column] ? 1 : 0;
                        assertEquals(drawn[row][column], drawn[y2 - 1 - row][x2 - 1 - column]);
                        assertEquals(drawn[row][column], drawn[row][x2 - 1 - column]);
                    }
                }
                assertEquals(4 * 6 * thickness, total);
            }
        }
    }

    /** {@link #draw} fails on any pixel drawn twice, so this covers every way the parts can cross. */
    @Test
    void crossingShapesShareTheirPixels() {
        for (int thickness = 1; thickness <= 4; thickness++) {
            for (int degrees = 0; degrees < 360; degrees += 3) {
                double x = 200.0 + 70.0 * Math.cos(Math.toRadians(degrees));
                double y = 150.0 + 70.0 * Math.sin(Math.toRadians(degrees));
                CrosshairPixels together = new CrosshairPixels(WIDTH, HEIGHT, thickness);
                together.ring(x, y, 30.0);
                together.ring(x, y, 36.0);
                together.line(200.0, 150.0, x, y);
                // On the ring and the line at once.
                double crossX = x - 30.0 * Math.cos(Math.toRadians(degrees));
                double crossY = y - 30.0 * Math.sin(Math.toRadians(degrees));
                together.cross(crossX, crossY, 2.0, 9);
                boolean[][] drawn = draw(together);

                CrosshairPixels[] parts = new CrosshairPixels[4];
                for (int i = 0; i < parts.length; i++) {
                    parts[i] = new CrosshairPixels(WIDTH, HEIGHT, thickness);
                }
                parts[0].ring(x, y, 30.0);
                parts[1].ring(x, y, 36.0);
                parts[2].line(200.0, 150.0, x, y);
                parts[3].cross(crossX, crossY, 2.0, 9);
                boolean[][] any = new boolean[HEIGHT][WIDTH];
                for (CrosshairPixels part : parts) {
                    part.forEachRun((row, from, to) -> {
                        for (int column = from; column < to; column++) {
                            any[row][column] = true;
                        }
                    });
                }
                for (int row = 0; row < HEIGHT; row++) {
                    for (int column = 0; column < WIDTH; column++) {
                        assertEquals(any[row][column], drawn[row][column]);
                    }
                }
            }
        }
    }

    @Test
    void staysInsideTheWindow() {
        CrosshairPixels pixels = new CrosshairPixels(WIDTH, HEIGHT, 2);
        pixels.ring(0.0, 0.0, 50.0);
        pixels.ring(400.0, 300.0, 50.0);
        pixels.line(-100.0, -100.0, 500.0, 400.0);
        pixels.cross(0.0, 299.0, 2.0, 9);
        pixels.cross(-5000.0, 90000.0, 2.0, 9);
        boolean[][] drawn = draw(pixels);
        assertTrue(drawn[0][49] || drawn[0][50]);
    }
}
