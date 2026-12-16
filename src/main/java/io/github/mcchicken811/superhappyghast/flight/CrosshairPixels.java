package io.github.mcchicken811.superhappyghast.flight;

import java.util.Arrays;

/**
 * The pixels the flight crosshair covers: rings, lines and crosses of one thickness, joined into one shape. Inverting a
 * pixel twice restores its colour, so every pixel may be drawn only once, also where shapes meet or cross. Choosing the
 * pixels here rather than leaving it to the graphics card guarantees that, and that no line has holes.
 *
 * <p>Positions are in the window's own pixels, from its top left corner. A pixel belongs to a shape if its centre does.
 */
public final class CrosshairPixels {
    // A span is a row, its first column and the column after its last, packed so that sorting puts them in order.
    private static final int BITS = 21;
    private static final int MASK = (1 << BITS) - 1;

    private final int width;
    private final int height;
    private final int thickness;
    private long[] spans = new long[1024];
    private int count;

    /**
     * Creates an empty shape.
     *
     * @param width the window's width. Pixels outside the window are left out.
     * @param height the window's height
     * @param thickness how thick to draw, at least 1. Thinner lines would miss some pixels and have holes.
     */
    public CrosshairPixels(int width, int height, int thickness) {
        this.width = width;
        this.height = height;
        this.thickness = thickness;
    }

    /**
     * Moves a coordinate to the nearest one where rings and crosses come out symmetrical. They then also keep the same
     * pixels as they move, instead of flickering, and stay concentric.
     *
     * @param position the coordinate
     * @return the coordinate to use, at most half a pixel away
     */
    public double snap(double position) {
        return firstPixel(position) + thickness / 2.0;
    }

    /**
     * Adds a circle's outline.
     *
     * @param x the centre, which is {@linkplain #snap snapped}
     * @param y the centre
     * @param radius the radius to the middle of the outline
     */
    public void ring(double x, double y, double radius) {
        // Twice the centre, a whole number, mirrors the right half onto the left.
        int mirror = 2 * firstPixel(x) + thickness;
        double centreX = mirror / 2.0;
        double centreY = snap(y);
        // Fractions that doubles hold exactly. Rounding errors could otherwise leave out a pixel on the very edge.
        double exact = Math.round(radius * 64.0) / 64.0;
        double outer = exact + thickness / 2.0;
        double inner = Math.max(0.0, exact - thickness / 2.0);
        for (int row = firstRow(centreY - outer); row < lastRow(centreY + outer); row++) {
            double up = row + 0.5 - centreY;
            double reach = Math.sqrt(Math.max(0.0, outer * outer - up * up));
            double hole = Math.sqrt(Math.max(0.0, inner * inner - up * up));
            int from = firstCentre(centreX + hole);
            int to = firstCentre(centreX + reach);
            add(row, from, to);
            add(row, mirror - to, mirror - from);
        }
    }

    /**
     * Adds a straight line with square ends.
     *
     * @param fromX where it starts
     * @param fromY where it starts
     * @param toX where it ends
     * @param toY where it ends
     */
    public void line(double fromX, double fromY, double toX, double toY) {
        double length = Math.hypot(toX - fromX, toY - fromY);
        if (length == 0.0) {
            return;
        }
        double alongX = (toX - fromX) / length;
        double alongY = (toY - fromY) / length;
        double half = thickness / 2.0;
        // A row more than needed on each side, so rounding can't leave one out.
        double tall = half + 1.0;
        for (int row = firstRow(Math.min(fromY, toY) - tall); row < lastRow(Math.max(fromY, toY) + tall); row++) {
            double down = row + 0.5 - fromY;
            // The columns that lie between the line's ends and also between its sides.
            double[] ends = between(alongX, alongY * down, 0.0, length);
            double[] sides = between(-alongY, alongX * down, -half, half);
            add(row, firstCentre(fromX + Math.max(ends[0], sides[0])),
                    firstCentre(fromX + Math.min(ends[1], sides[1])));
        }
    }

    /**
     * Adds an upright cross with an open middle.
     *
     * @param x the centre, which is {@linkplain #snap snapped}
     * @param y the centre
     * @param inner how far from the centre the arms start
     * @param length the arms' length
     */
    public void cross(double x, double y, double inner, int length) {
        int left = firstPixel(x);
        int top = firstPixel(y);
        // Whole pixels, the same on all four sides.
        int gap = (int) Math.round(inner - thickness / 2.0);
        rectangle(left - gap - length, top, length, thickness);
        rectangle(left + thickness + gap, top, length, thickness);
        rectangle(left, top - gap - length, thickness, length);
        rectangle(left, top + thickness + gap, thickness, length);
    }

    /**
     * Hands out the pixels as rows of neighbouring ones. No two rows share a pixel.
     *
     * @param consumer receives each row
     */
    public void forEachRun(RunConsumer consumer) {
        Arrays.sort(spans, 0, count);
        int next = 0;
        while (next < count) {
            int row = row(spans[next]);
            int from = from(spans[next]);
            int to = to(spans[next]);
            for (next++; next < count && row(spans[next]) == row && from(spans[next]) <= to; next++) {
                to = Math.max(to, to(spans[next]));
            }
            consumer.accept(row, from, to);
        }
    }

    private void rectangle(int x, int y, int wide, int tall) {
        for (int row = Math.max(0, y); row < Math.min(height, y + tall); row++) {
            add(row, x, x + wide);
        }
    }

    private void add(int row, int from, int to) {
        int first = Math.max(0, from);
        int end = Math.min(width, to);
        if (first >= end) {
            return;
        }
        if (count == spans.length) {
            spans = Arrays.copyOf(spans, count * 2);
        }
        spans[count++] = (long) row << 2 * BITS | (long) first << BITS | end;
    }

    // Where low <= slope * x + offset < high.
    private static double[] between(double slope, double offset, double low, double high) {
        if (Math.abs(slope) < 1.0E-9) {
            return offset >= low && offset < high
                    ? new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY} : new double[] {0.0, 0.0};
        }
        double a = (low - offset) / slope;
        double b = (high - offset) / slope;
        return new double[] {Math.min(a, b), Math.max(a, b)};
    }

    private int firstPixel(double centre) {
        return (int) Math.round(centre - thickness / 2.0);
    }

    // The first column or row whose centre is at this coordinate or past it.
    private static int firstCentre(double coordinate) {
        return (int) Math.ceil(coordinate - 0.5);
    }

    private static int firstRow(double top) {
        return Math.max(0, firstCentre(top));
    }

    private int lastRow(double bottom) {
        return Math.min(height, firstCentre(bottom));
    }

    private static int row(long span) {
        return (int) (span >> 2 * BITS);
    }

    private static int from(long span) {
        return (int) (span >> BITS) & MASK;
    }

    private static int to(long span) {
        return (int) span & MASK;
    }

    /** Receives neighbouring pixels of one row. */
    @FunctionalInterface
    public interface RunConsumer {
        /**
         * Takes one run of pixels.
         *
         * @param row the row, counted from the top
         * @param from the first column
         * @param to the column after the last
         */
        void accept(int row, int from, int to);
    }
}
