package com.hanziwriter.model.geometry;

public class Point {
    public double x;
    public double y;

    public Point(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public Point subtract(Point other) {
        return new Point(x - other.x, y - other.y);
    }

    public double magnitude() {
        return Math.sqrt(x * x + y * y);
    }

    public Point multiply(double scalar) {
        return new Point(x * scalar, y * scalar);
    }

    public Point divide(double scalar) {
        if (scalar == 0) return new Point(0, 0);
        return new Point(x / scalar, y / scalar);
    }

    public Point add(Point other) {
        return new Point(x + other.x, y + other.y);
    }

    public double distanceTo(Point other) {
        return subtract(other).magnitude();
    }

    public Point copy() {
        return new Point(x, y);
    }

    public Point round(int precision) {
        double multiplier = precision * 10.0;
        return new Point(
            Math.round(multiplier * x) / multiplier,
            Math.round(multiplier * y) / multiplier
        );
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Point)) return false;
        Point other = (Point) obj;
        return x == other.x && y == other.y;
    }

    @Override
    public String toString() {
        return String.format("(%.2f, %.2f)", x, y);
    }
}
