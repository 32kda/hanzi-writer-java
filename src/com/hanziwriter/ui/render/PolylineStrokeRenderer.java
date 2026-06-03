package com.hanziwriter.ui.render;

import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;

import java.awt.*;
import java.awt.geom.GeneralPath;
import java.util.List;

public class PolylineStrokeRenderer implements StrokeRenderer {

    @Override
    public void drawWhole(Graphics2D g2, List<Point> points, double opacity, int strokeWidth) {
        if (points.size() < 2) return;
        GeneralPath path = buildClosedPath(points);
        Composite saved = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacity));
        g2.fill(path);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(path);
        g2.setComposite(saved);
    }

    @Override
    public void drawPortion(Graphics2D g2, List<Point> points, double portion) {
        if (points.size() < 2 || portion <= 0) return;
        if (portion >= 0.99) {
            drawWhole(g2, points, 1.0, 1);
            return;
        }
        double totalLength = GeometryUtils.length(points);
        double targetLength = totalLength * portion;
        if (targetLength <= 0) return;

        GeneralPath path = new GeneralPath();
        path.moveTo(points.get(0).x, points.get(0).y);
        double currentLength = 0;
        Point lastPoint = points.get(0);
        boolean reached = false;
        for (int i = 1; i < points.size(); i++) {
            Point p = points.get(i);
            double segLen = GeometryUtils.distance(p, lastPoint);
            if (!reached && currentLength + segLen >= targetLength) {
                double remaining = targetLength - currentLength;
                Point partial = GeometryUtils.extendPointOnLine(lastPoint, p, remaining);
                path.lineTo(partial.x, partial.y);
                reached = true;
            } else if (!reached) {
                path.lineTo(p.x, p.y);
                currentLength += segLen;
            }
            lastPoint = points.get(i);
        }
        path.closePath();
        g2.fill(path);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(path);
    }

    private static GeneralPath buildClosedPath(List<Point> points) {
        GeneralPath path = new GeneralPath();
        path.moveTo(points.get(0).x, points.get(0).y);
        for (int i = 1; i < points.size(); i++) {
            path.lineTo(points.get(i).x, points.get(i).y);
        }
        path.closePath();
        return path;
    }
}
