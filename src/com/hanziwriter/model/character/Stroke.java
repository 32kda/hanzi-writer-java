package com.hanziwriter.model.character;

import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;

import java.util.List;
import java.util.stream.Collectors;

public class Stroke {
    private final String path;
    private final List<Point> points;
    private final int strokeNum;
    private final boolean isInRadical;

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
}
