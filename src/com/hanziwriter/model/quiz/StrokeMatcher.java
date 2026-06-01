package com.hanziwriter.model.quiz;

import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StrokeMatcher {
    private static final double COSINE_SIMILARITY_THRESHOLD = 0;
    private static final double START_AND_END_DIST_THRESHOLD = 250;
    private static final double FRECHET_THRESHOLD = 0.4;
    private static final double MIN_LEN_THRESHOLD = 0.35;
    private static final double AVERAGE_DISTANCE_THRESHOLD = 350;

    public static class MatchResult {
        private final boolean isMatch;
        private final double averageDistance;
        private final boolean isStrokeBackwards;

        public MatchResult(boolean isMatch, double averageDistance, boolean isStrokeBackwards) {
            this.isMatch = isMatch;
            this.averageDistance = averageDistance;
            this.isStrokeBackwards = isStrokeBackwards;
        }

        public boolean isMatch() { return isMatch; }
        public double getAverageDistance() { return averageDistance; }
        public boolean isStrokeBackwards() { return isStrokeBackwards; }
    }

    public static MatchResult checkMatch(List<Point> userPoints, Character character, int strokeNum, double leniency) {
        return checkMatchImpl(userPoints, character, strokeNum, leniency, true);
    }

    private static MatchResult checkMatchImpl(List<Point> userPoints, Character character, int strokeNum,
                                               double leniency, boolean checkBackwards) {
        List<Point> points = GeometryUtils.stripDuplicates(userPoints);
        if (points.size() < 2) {
            return new MatchResult(false, 0, false);
        }

        Stroke targetStroke = character.getStrokes().get(strokeNum);
        double avgDist = targetStroke.getAverageDistance(points);

        double distMod = 0.5;
        boolean withinDistThresh = avgDist <= AVERAGE_DISTANCE_THRESHOLD * distMod * leniency;

        if (!withinDistThresh) {
            return new MatchResult(false, avgDist, false);
        }

        boolean startAndEndMatch = startAndEndMatches(points, targetStroke, leniency);
        boolean directionMatch = directionMatches(points, targetStroke);
        boolean shapeMatch = shapeMatches(points, targetStroke, leniency);
        boolean lengthMatch = lengthMatches(points, targetStroke, leniency);

        boolean isMatch = startAndEndMatch && directionMatch && shapeMatch && lengthMatch;

        if (checkBackwards && !isMatch) {
            List<Point> reversed = new ArrayList<>(points);
            Collections.reverse(reversed);
            MatchResult backwardsResult = checkMatchImpl(reversed, character, strokeNum, leniency, false);
            if (backwardsResult.isMatch()) {
                return new MatchResult(false, avgDist, true);
            }
        }

        return new MatchResult(isMatch, avgDist, false);
    }

    private static boolean startAndEndMatches(List<Point> points, Stroke stroke, double leniency) {
        Point startPoint = points.get(0);
        Point endPoint = points.get(points.size() - 1);
        double startingDist = GeometryUtils.distance(startPoint, stroke.getStartingPoint());
        double endingDist = GeometryUtils.distance(endPoint, stroke.getEndingPoint());
        return startingDist <= START_AND_END_DIST_THRESHOLD * leniency
            && endingDist <= START_AND_END_DIST_THRESHOLD * leniency;
    }

    private static boolean directionMatches(List<Point> points, Stroke stroke) {
        List<Point> edgeVectors = GeometryUtils.getEdgeVectors(points);
        List<Point> strokeVectors = stroke.getVectors();
        if (edgeVectors.isEmpty()) return true;
        double totalSimilarity = 0;
        for (Point edgeVector : edgeVectors) {
            double maxSimilarity = 0;
            for (Point strokeVector : strokeVectors) {
                double similarity = GeometryUtils.cosineSimilarity(strokeVector, edgeVector);
                maxSimilarity = Math.max(maxSimilarity, similarity);
            }
            totalSimilarity += maxSimilarity;
        }
        return totalSimilarity / edgeVectors.size() > COSINE_SIMILARITY_THRESHOLD;
    }

    private static boolean shapeMatches(List<Point> points, Stroke stroke, double leniency) {
        return GeometryUtils.shapeFit(points, stroke.getPoints(), leniency);
    }

    private static boolean lengthMatches(List<Point> points, Stroke stroke, double leniency) {
        double userLength = GeometryUtils.length(points);
        double strokeLength = stroke.getLength();
        if (strokeLength == 0) return true;
        return leniency * (userLength + 25) / (strokeLength + 25) >= MIN_LEN_THRESHOLD;
    }
}
