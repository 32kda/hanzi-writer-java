package com.hanziwriter.model.geometry;

import java.util.ArrayList;
import java.util.List;

public interface PathSegment {
    <T> T accept(PathSegmentVisitor<T> visitor);
    Point getEndPoint();
}

interface PathSegmentVisitor<T> {
    T visit(MoveTo seg);
    T visit(LineTo seg);
    T visit(HorizontalLineTo seg);
    T visit(VerticalLineTo seg);
    T visit(CubicCurve seg);
    T visit(SmoothCubicCurve seg);
    T visit(QuadraticCurve seg);
    T visit(SmoothQuadraticCurve seg);
    T visit(Arc seg);
    T visit(ClosePath seg);
}

class MoveTo implements PathSegment {
    final double x, y;

    MoveTo(double x, double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class LineTo implements PathSegment {
    final double x, y;

    LineTo(double x, double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class HorizontalLineTo implements PathSegment {
    final double x;

    HorizontalLineTo(double x) {
        this.x = x;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, 0);
    }
}

class VerticalLineTo implements PathSegment {
    final double y;

    VerticalLineTo(double y) {
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(0, y);
    }
}

class CubicCurve implements PathSegment {
    final double cx1, cy1, cx2, cy2, x, y;

    CubicCurve(double cx1, double cy1, double cx2, double cy2, double x, double y) {
        this.cx1 = cx1;
        this.cy1 = cy1;
        this.cx2 = cx2;
        this.cy2 = cy2;
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class SmoothCubicCurve implements PathSegment {
    final double cx2, cy2, x, y;

    SmoothCubicCurve(double cx2, double cy2, double x, double y) {
        this.cx2 = cx2;
        this.cy2 = cy2;
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class QuadraticCurve implements PathSegment {
    final double cx, cy, x, y;

    QuadraticCurve(double cx, double cy, double x, double y) {
        this.cx = cx;
        this.cy = cy;
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class SmoothQuadraticCurve implements PathSegment {
    final double x, y;

    SmoothQuadraticCurve(double x, double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class Arc implements PathSegment {
    final double rx, ry, xAxisRot, x, y;
    final boolean largeArc, sweep;

    Arc(double rx, double ry, double xAxisRot, boolean largeArc, boolean sweep, double x, double y) {
        this.rx = rx;
        this.ry = ry;
        this.xAxisRot = xAxisRot;
        this.largeArc = largeArc;
        this.sweep = sweep;
        this.x = x;
        this.y = y;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return new Point(x, y);
    }
}

class ClosePath implements PathSegment {
    final boolean relative;

    ClosePath(boolean relative) {
        this.relative = relative;
    }

    @Override
    public <T> T accept(PathSegmentVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public Point getEndPoint() {
        return null;
    }
}
