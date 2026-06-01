package com.hanziwriter.model.geometry;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class GeometryUtilsTest {

    @Test
    void testDistance() {
        Point a = new Point(0, 0);
        Point b = new Point(3, 4);
        assertEquals(5.0, GeometryUtils.distance(a, b), 0.001);
    }

    @Test
    void testLength() {
        List<Point> points = Arrays.asList(
            new Point(0, 0),
            new Point(3, 4),
            new Point(6, 4)
        );
        assertEquals(8.0, GeometryUtils.length(points), 0.001);
    }

    @Test
    void testStripDuplicates() {
        List<Point> points = Arrays.asList(
            new Point(0, 0),
            new Point(0, 0),
            new Point(1, 1),
            new Point(1, 1),
            new Point(2, 2)
        );
        List<Point> stripped = GeometryUtils.stripDuplicates(points);
        assertEquals(3, stripped.size());
    }

    @Test
    void testSubdivideCurve() {
        List<Point> points = Arrays.asList(
            new Point(0, 0),
            new Point(100, 0)
        );
        List<Point> subdivided = GeometryUtils.subdivideCurve(points, 20);
        assertTrue(subdivided.size() > 2);
    }

    @Test
    void testCosineSimilarity() {
        Point a = new Point(1, 0);
        Point b = new Point(1, 0);
        assertEquals(1.0, GeometryUtils.cosineSimilarity(a, b), 0.001);
        Point c = new Point(0, 1);
        assertEquals(0.0, GeometryUtils.cosineSimilarity(a, c), 0.001);
        Point d = new Point(-1, 0);
        assertEquals(-1.0, GeometryUtils.cosineSimilarity(a, d), 0.001);
    }

    @Test
    void testExtendPointOnLine() {
        Point p1 = new Point(0, 0);
        Point p2 = new Point(10, 0);
        Point extended = GeometryUtils.extendPointOnLine(p1, p2, 5);
        assertEquals(15.0, extended.x, 0.001);
        assertEquals(0.0, extended.y, 0.001);
    }

    @Test
    void testFrechetDist() {
        List<Point> c1 = Arrays.asList(new Point(0, 0), new Point(5, 0), new Point(10, 0));
        List<Point> c2 = Arrays.asList(new Point(0, 0.1), new Point(5, 0.1), new Point(10, 0.1));
        double dist = GeometryUtils.frechetDist(c1, c2);
        assertTrue(dist > 0);
        assertTrue(dist < 1);
    }

    @Test
    void testShapeFitIdentical() {
        List<Point> curve = Arrays.asList(
            new Point(0, 0), new Point(5, 0), new Point(10, 0)
        );
        assertTrue(GeometryUtils.shapeFit(curve, curve, 1.0));
    }

    @Test
    void testFilterParallelPoints() {
        List<Point> points = Arrays.asList(
            new Point(0, 0), new Point(5, 0), new Point(10, 0)
        );
        List<Point> filtered = GeometryUtils.filterParallelPoints(points);
        assertEquals(2, filtered.size());
    }

    @Test
    void testRotate() {
        List<Point> curve = Arrays.asList(new Point(0, 0), new Point(1, 0));
        List<Point> rotated = GeometryUtils.rotate(curve, Math.PI / 2);
        assertEquals(0.0, rotated.get(1).x, 0.001);
        assertEquals(1.0, rotated.get(1).y, 0.001);
    }

    @Test
    void testNormalizeCurve() {
        List<Point> curve = Arrays.asList(
            new Point(0, 0), new Point(5, 0), new Point(10, 0)
        );
        List<Point> normalized = GeometryUtils.normalizeCurve(curve);
        assertFalse(normalized.isEmpty());
        assertTrue(normalized.size() >= 27);
    }

    @Test
    void testOutlineCurve() {
        List<Point> curve = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            curve.add(new Point(i, Math.sin(i * 0.1) * 5));
        }
        List<Point> outlined = GeometryUtils.outlineCurve(curve, 30);
        assertEquals(30, outlined.size());
    }

    @Test
    void testExtendStart() {
        List<Point> points = Arrays.asList(
            new Point(5, 0), new Point(10, 0)
        );
        List<Point> extended = GeometryUtils.extendStart(points, 3);
        assertEquals(2.0, extended.get(0).x, 0.001);
        assertEquals(0.0, extended.get(0).y, 0.001);
    }
}
