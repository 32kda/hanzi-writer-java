package com.hanziwriter.model.geometry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class GeometryUtils {

    public static Point subtract(Point p1, Point p2) {
        return new Point(p1.x - p2.x, p1.y - p2.y);
    }

    public static double distance(Point p1, Point p2) {
        return p1.distanceTo(p2);
    }

    public static double magnitude(Point point) {
        return point.magnitude();
    }

    public static double length(List<Point> points) {
        if (points.size() < 2) return 0;
        double total = 0;
        Point lastPoint = points.get(0);
        for (int i = 1; i < points.size(); i++) {
            total += distance(lastPoint, points.get(i));
            lastPoint = points.get(i);
        }
        return total;
    }

    public static Point extendPointOnLine(Point p1, Point p2, double dist) {
        Point vect = subtract(p2, p1);
        double norm = dist / magnitude(vect);
        return new Point(
            p2.x + norm * vect.x,
            p2.y + norm * vect.y
        );
    }

    public static double cosineSimilarity(Point p1, Point p2) {
        double dotProduct = p1.x * p2.x + p1.y * p2.y;
        double mag1 = magnitude(p1);
        double mag2 = magnitude(p2);
        if (mag1 == 0 || mag2 == 0) return 0;
        return dotProduct / mag1 / mag2;
    }

    public static List<Point> getEdgeVectors(List<Point> points) {
        List<Point> vectors = new ArrayList<>();
        Point lastPoint = points.get(0);
        for (int i = 1; i < points.size(); i++) {
            vectors.add(subtract(points.get(i), lastPoint));
            lastPoint = points.get(i);
        }
        return vectors;
    }

    public static List<Point> filterParallelPoints(List<Point> points) {
        if (points.size() < 3) return new ArrayList<>(points);
        
        List<Point> filtered = new ArrayList<>();
        filtered.add(points.get(0));
        filtered.add(points.get(1));
        
        for (int i = 2; i < points.size(); i++) {
            Point current = points.get(i);
            Point last = filtered.get(filtered.size() - 1);
            Point secondLast = filtered.get(filtered.size() - 2);
            
            Point curVect = subtract(current, last);
            Point prevVect = subtract(last, secondLast);
            
            double crossProduct = curVect.y * prevVect.x - curVect.x * prevVect.y;
            
            if (crossProduct != 0) {
                filtered.add(current);
            } else {
                filtered.remove(filtered.size() - 1);
                filtered.add(current);
            }
        }
        
        return filtered;
    }

    public static List<Point> extendStart(List<Point> points, double dist) {
        List<Point> filtered = filterParallelPoints(points);
        if (filtered.size() < 2) return filtered;
        
        Point p1 = filtered.get(1);
        Point p2 = filtered.get(0);
        Point newStart = extendPointOnLine(p1, p2, dist);
        
        List<Point> extended = new ArrayList<>();
        extended.add(newStart);
        extended.addAll(filtered.subList(1, filtered.size()));
        return extended;
    }

    public static List<Point> subdivideCurve(List<Point> curve, double maxLen) {
        if (curve.size() < 2) return new ArrayList<>(curve);
        
        List<Point> newCurve = new ArrayList<>();
        newCurve.add(curve.get(0));
        
        for (int i = 1; i < curve.size(); i++) {
            Point prevPoint = newCurve.get(newCurve.size() - 1);
            Point point = curve.get(i);
            double segLen = distance(point, prevPoint);
            
            if (segLen > maxLen) {
                int numNewPoints = (int) Math.ceil(segLen / maxLen);
                double newSegLen = segLen / numNewPoints;
                
                for (int j = 0; j < numNewPoints; j++) {
                    newCurve.add(extendPointOnLine(point, prevPoint, -1 * newSegLen * (j + 1)));
                }
            } else {
                newCurve.add(point);
            }
        }
        
        return newCurve;
    }

    public static double frechetDist(List<Point> curve1, List<Point> curve2) {
        List<Point> longCurve = curve1.size() >= curve2.size() ? curve1 : curve2;
        List<Point> shortCurve = curve1.size() >= curve2.size() ? curve2 : curve1;
        
        double[][] results = new double[longCurve.size()][shortCurve.size()];
        
        for (int i = 0; i < longCurve.size(); i++) {
            for (int j = 0; j < shortCurve.size(); j++) {
                if (i == 0 && j == 0) {
                    results[i][j] = distance(longCurve.get(0), shortCurve.get(0));
                } else if (i > 0 && j == 0) {
                    results[i][j] = Math.max(results[i - 1][0], distance(longCurve.get(i), shortCurve.get(0)));
                } else if (i == 0 && j > 0) {
                    results[i][j] = Math.max(results[0][j - 1], distance(longCurve.get(0), shortCurve.get(j)));
                } else {
                    results[i][j] = Math.max(
                        min(results[i - 1][j], results[i - 1][j - 1], results[i][j - 1]),
                        distance(longCurve.get(i), shortCurve.get(j))
                    );
                }
            }
        }
        
        return results[longCurve.size() - 1][shortCurve.size() - 1];
    }

    public static double min(double... values) {
        return Arrays.stream(values).min().orElse(0);
    }

    public static double average(List<Double> values) {
        if (values.isEmpty()) return 0;
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    public static List<Point> outlineCurve(List<Point> curve, int numPoints) {
        if (curve.size() < 2) return new ArrayList<>(curve);
        
        double curveLen = length(curve);
        double segmentLen = curveLen / (numPoints - 1);
        
        List<Point> outlinePoints = new ArrayList<>();
        outlinePoints.add(curve.get(0));
        
        List<Point> remainingCurvePoints = new ArrayList<>(curve.subList(1, curve.size()));
        
        for (int i = 0; i < numPoints - 2; i++) {
            Point lastPoint = outlinePoints.get(outlinePoints.size() - 1);
            double remainingDist = segmentLen;
            boolean outlinePointFound = false;
            
            while (!outlinePointFound && !remainingCurvePoints.isEmpty()) {
                double nextPointDist = distance(lastPoint, remainingCurvePoints.get(0));
                
                if (nextPointDist < remainingDist) {
                    remainingDist -= nextPointDist;
                    lastPoint = remainingCurvePoints.remove(0);
                } else {
                    Point nextPoint = extendPointOnLine(lastPoint, remainingCurvePoints.get(0), remainingDist - nextPointDist);
                    outlinePoints.add(nextPoint);
                    outlinePointFound = true;
                }
            }
        }
        
        outlinePoints.add(curve.get(curve.size() - 1));
        return outlinePoints;
    }

    public static List<Point> normalizeCurve(List<Point> curve) {
        List<Point> outlined = outlineCurve(curve, 30);
        
        double meanX = average(outlined.stream().map(p -> p.x).collect(Collectors.toList()));
        double meanY = average(outlined.stream().map(p -> p.y).collect(Collectors.toList()));
        
        List<Point> translated = outlined.stream()
            .map(p -> new Point(p.x - meanX, p.y - meanY))
            .collect(Collectors.toList());
        
        double scale = Math.sqrt(average(Arrays.asList(
            Math.pow(translated.get(0).x, 2) + Math.pow(translated.get(0).y, 2),
            Math.pow(translated.get(translated.size() - 1).x, 2) + Math.pow(translated.get(translated.size() - 1).y, 2)
        )));
        
        List<Point> scaled = translated.stream()
            .map(p -> new Point(p.x / scale, p.y / scale))
            .collect(Collectors.toList());
        
        return subdivideCurve(scaled, 0.05);
    }

    public static List<Point> rotate(List<Point> curve, double theta) {
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        return curve.stream()
            .map(p -> new Point(
                cos * p.x - sin * p.y,
                sin * p.x + cos * p.y
            ))
            .collect(Collectors.toList());
    }

    public static List<Point> stripDuplicates(List<Point> points) {
        if (points.size() < 2) return new ArrayList<>(points);
        
        List<Point> deduped = new ArrayList<>();
        deduped.add(points.get(0));
        
        for (int i = 1; i < points.size(); i++) {
            Point current = points.get(i);
            Point last = deduped.get(deduped.size() - 1);
            if (!current.equals(last)) {
                deduped.add(current);
            }
        }
        
        return deduped;
    }

    public static boolean shapeFit(List<Point> curve1, List<Point> curve2, double leniency) {
        List<Point> normCurve1 = normalizeCurve(curve1);
        List<Point> normCurve2 = normalizeCurve(curve2);
        
        double[] rotations = {Math.PI / 16, Math.PI / 32, 0, -Math.PI / 32, -Math.PI / 16};
        
        double minDist = Double.MAX_VALUE;
        for (double theta : rotations) {
            List<Point> rotated = rotate(normCurve2, theta);
            double dist = frechetDist(normCurve1, rotated);
            if (dist < minDist) {
                minDist = dist;
            }
        }
        
        return minDist <= 0.4 * leniency;
    }
}
