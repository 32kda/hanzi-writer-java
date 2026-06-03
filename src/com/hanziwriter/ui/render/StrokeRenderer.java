package com.hanziwriter.ui.render;

import com.hanziwriter.model.geometry.Point;

import java.awt.*;
import java.util.List;

public interface StrokeRenderer {
    void drawWhole(Graphics2D g2, List<Point> points, double opacity, int strokeWidth);
    void drawPortion(Graphics2D g2, List<Point> points, double portion);
}
