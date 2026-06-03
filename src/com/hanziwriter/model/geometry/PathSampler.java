package com.hanziwriter.model.geometry;

import java.util.ArrayList;
import java.util.List;

public class PathSampler {

    public static List<Point> sample(List<PathSegment> segments, int segmentsPerCurve) {
        if (segments == null || segments.isEmpty()) {
            return new ArrayList<>();
        }

        List<Point> result = new ArrayList<>();
        Point current = new Point(0, 0);
        Point prevControl = current;
        Point moveToPos = current;

        for (PathSegment seg : segments) {
            if (seg instanceof MoveTo) {
                MoveTo m = (MoveTo) seg;
                current = new Point(m.x, m.y);
                prevControl = current;
                moveToPos = current;
                result.add(current);
            } else if (seg instanceof LineTo) {
                LineTo l = (LineTo) seg;
                Point end = new Point(l.x, l.y);
                result.add(end);
                current = end;
            } else if (seg instanceof HorizontalLineTo) {
                HorizontalLineTo h = (HorizontalLineTo) seg;
                Point end = new Point(h.x, current.y);
                result.add(end);
                current = end;
            } else if (seg instanceof VerticalLineTo) {
                VerticalLineTo v = (VerticalLineTo) seg;
                Point end = new Point(current.x, v.y);
                result.add(end);
                current = end;
            } else if (seg instanceof CubicCurve) {
                CubicCurve c = (CubicCurve) seg;
                Point p0 = current;
                Point p1 = new Point(c.cx1, c.cy1);
                Point p2 = new Point(c.cx2, c.cy2);
                Point p3 = new Point(c.x, c.y);
                List<Point> sampled = sampleCubicBezier(p0, p1, p2, p3, segmentsPerCurve);
                for (int i = 1; i < sampled.size(); i++) {
                    result.add(sampled.get(i));
                }
                current = p3;
                prevControl = p2;
            } else if (seg instanceof SmoothCubicCurve) {
                SmoothCubicCurve s = (SmoothCubicCurve) seg;
                Point p1 = reflectControl(current, prevControl);
                Point p2 = new Point(s.cx2, s.cy2);
                Point p3 = new Point(s.x, s.y);
                List<Point> sampled = sampleCubicBezier(current, p1, p2, p3, segmentsPerCurve);
                for (int i = 1; i < sampled.size(); i++) {
                    result.add(sampled.get(i));
                }
                current = p3;
                prevControl = p2;
            } else if (seg instanceof QuadraticCurve) {
                QuadraticCurve q = (QuadraticCurve) seg;
                Point p1 = new Point(q.cx, q.cy);
                Point p2 = new Point(q.x, q.y);
                List<Point> sampled = sampleQuadraticBezier(current, p1, p2, segmentsPerCurve);
                for (int i = 1; i < sampled.size(); i++) {
                    result.add(sampled.get(i));
                }
                current = p2;
                prevControl = p1;
            } else if (seg instanceof SmoothQuadraticCurve) {
                SmoothQuadraticCurve t = (SmoothQuadraticCurve) seg;
                Point p1 = reflectControl(current, prevControl);
                Point p2 = new Point(t.x, t.y);
                List<Point> sampled = sampleQuadraticBezier(current, p1, p2, segmentsPerCurve);
                for (int i = 1; i < sampled.size(); i++) {
                    result.add(sampled.get(i));
                }
                current = p2;
                prevControl = p1;
            } else if (seg instanceof Arc) {
                Arc a = (Arc) seg;
                Point end = new Point(a.x, a.y);
                for (int i = 1; i <= segmentsPerCurve; i++) {
                    double t = (double) i / segmentsPerCurve;
                    double x = current.x + (end.x - current.x) * t;
                    double y = current.y + (end.y - current.y) * t;
                    result.add(new Point(x, y));
                }
                current = end;
            } else if (seg instanceof ClosePath) {
                result.add(moveToPos);
                current = moveToPos;
            }
        }

        return removeNearDuplicates(result);
    }

    public static List<Point> sampleCubicBezier(Point p0, Point p1, Point p2, Point p3, int segments) {
        List<Point> result = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double u = 1 - t;
            double x = u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x;
            double y = u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y;
            result.add(new Point(x, y));
        }
        return result;
    }

    public static List<Point> sampleQuadraticBezier(Point p0, Point p1, Point p2, int segments) {
        List<Point> result = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double u = 1 - t;
            double x = u * u * p0.x + 2 * u * t * p1.x + t * t * p2.x;
            double y = u * u * p0.y + 2 * u * t * p1.y + t * t * p2.y;
            result.add(new Point(x, y));
        }
        return result;
    }

    private static Point reflectControl(Point current, Point prevControl) {
        return new Point(
            current.x + (current.x - prevControl.x),
            current.y + (current.y - prevControl.y)
        );
    }

    private static List<Point> removeNearDuplicates(List<Point> points) {
        if (points.isEmpty()) return new ArrayList<>();
        List<Point> result = new ArrayList<>();
        result.add(points.get(0));
        for (int i = 1; i < points.size(); i++) {
            if (points.get(i).distanceTo(points.get(i - 1)) > 0.5) {
                result.add(points.get(i));
            }
        }
        return result;
    }
}
