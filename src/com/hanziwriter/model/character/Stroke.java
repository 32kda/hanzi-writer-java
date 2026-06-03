package com.hanziwriter.model.character;

import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.PathSampler;
import com.hanziwriter.model.geometry.PathSegment;
import com.hanziwriter.model.geometry.Point;
import com.hanziwriter.model.geometry.SvgPathParser;

import java.util.List;

public class Stroke {
    private final String path;
    private final List<Point> points;
    private List<Point> outlinePoints;
    private final int strokeNum;
    private final boolean isInRadical;
    private List<PathSegment> parsedPath;

    public Stroke(String path, List<Point> points, int strokeNum, boolean isInRadical) {
        this.path = path;
        this.points = points;
        this.strokeNum = strokeNum;
        this.isInRadical = isInRadical;
    }

    public String getPath() {
        return path;
    }

    public List<Point> getPoints() {
        return points;
    }

    public List<Point> getOutlinePoints() {
        return outlinePoints;
    }

    public int getStrokeNum() {
        return strokeNum;
    }

    public boolean isInRadical() {
        return isInRadical;
    }

    public Point getStartingPoint() {
        return points.get(0);
    }

    public Point getEndingPoint() {
        return points.get(points.size() - 1);
    }

    public double getLength() {
        return GeometryUtils.length(points);
    }

    public List<Point> getVectors() {
        return GeometryUtils.getEdgeVectors(points);
    }

    public double getDistance(Point point) {
        return points.stream()
            .mapToDouble(p -> GeometryUtils.distance(p, point))
            .min()
            .orElse(Double.MAX_VALUE);
    }

    public double getAverageDistance(List<Point> userPoints) {
        double total = userPoints.stream()
            .mapToDouble(this::getDistance)
            .sum();
        return total / userPoints.size();
    }

    public boolean parseSvgPath(int segmentsPerCurve) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        List<PathSegment> parsed = SvgPathParser.parse(path);
        if (parsed.isEmpty()) {
            return false;
        }
        List<Point> sampled = PathSampler.sample(parsed, segmentsPerCurve);
        if (sampled.size() < 2) {
            return false;
        }
        this.parsedPath = parsed;
        this.outlinePoints = sampled;
        return true;
    }

    public List<PathSegment> getParsedPath() {
        return parsedPath;
    }
}
