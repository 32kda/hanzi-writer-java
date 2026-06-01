package com.hanziwriter.model.quiz;

import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.Point;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

class StrokeMatcherTest {
    private static final Random RNG = new Random(42);

    private Character makeHorizLine() {
        Stroke s = new Stroke(
            "M 200 450 L 824 450",
            Arrays.asList(
                new Point(200, 450), new Point(300, 450), new Point(400, 450),
                new Point(500, 450), new Point(600, 450), new Point(700, 450),
                new Point(824, 450)
            ),
            0, false
        );
        return new Character("一", Arrays.asList(s));
    }

    private Character makeTwoStrokeChar() {
        Stroke s0 = new Stroke("M 200 650 L 824 650",
            Arrays.asList(new Point(200, 650), new Point(400, 650), new Point(600, 650), new Point(824, 650)),
            0, false);
        Stroke s1 = new Stroke("M 312 250 L 712 250",
            Arrays.asList(new Point(312, 250), new Point(500, 250), new Point(712, 250)),
            1, false);
        return new Character("二", Arrays.asList(s0, s1));
    }

    private List<Point> addNoise(List<Point> points, double maxOffset) {
        List<Point> noisy = new ArrayList<>();
        for (Point p : points) {
            noisy.add(new Point(
                p.x + (RNG.nextDouble() - 0.5) * 2 * maxOffset,
                p.y + (RNG.nextDouble() - 0.5) * 2 * maxOffset
            ));
        }
        return noisy;
    }

    private List<Point> interpolate(List<Point> points, int numPoints) {
        List<Point> result = new ArrayList<>();
        for (int i = 0; i < points.size() - 1; i++) {
            Point from = points.get(i);
            Point to = points.get(i + 1);
            int steps = numPoints / (points.size() - 1);
            for (int j = 0; j < steps; j++) {
                double t = (double) j / steps;
                result.add(new Point(
                    from.x + (to.x - from.x) * t,
                    from.y + (to.y - from.y) * t
                ));
            }
        }
        result.add(points.get(points.size() - 1));
        return result;
    }

    @Test
    void testExactMatch() {
        Character c = makeHorizLine();
        double leniency = 5.0;
        StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(
            c.getStrokes().get(0).getPoints(), c, 0, leniency);
        assertTrue(result.isMatch(), "Exact stroke should match");
        assertFalse(result.isStrokeBackwards());
    }

    @Test
    void testMatchWithSmallNoise() {
        Character c = makeHorizLine();
        double leniency = 5.0;
        List<Point> noisy = addNoise(c.getStrokes().get(0).getPoints(), 10);
        StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(noisy, c, 0, leniency);
        assertTrue(result.isMatch(), "Stroke with small noise should match (leniency=" + leniency + ")");
    }

    @Test
    void testMatchWithNoiseAtDefaults() {
        Character c = makeHorizLine();
        List<Point> base = c.getStrokes().get(0).getPoints();
        for (int trial = 0; trial < 20; trial++) {
            List<Point> noisy = addNoise(base, 15);
            StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(noisy, c, 0, 5.0);
            assertTrue(result.isMatch(), "Should match with leniency 5.0 at trial " + trial);
        }
    }

    @Test
    void testBackwardsStroke() {
        Character c = makeHorizLine();
        List<Point> reversed = new ArrayList<>(c.getStrokes().get(0).getPoints());
        java.util.Collections.reverse(reversed);
        StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(reversed, c, 0, 1.0);
        assertTrue(result.isStrokeBackwards(), "Backwards stroke should be flagged as backwards");
    }

    @Test
    void testAcceptBackwards() {
        Character c = makeHorizLine();
        List<Point> reversed = new ArrayList<>(c.getStrokes().get(0).getPoints());
        java.util.Collections.reverse(reversed);
        StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(reversed, c, 0, 1.0);
        assertEquals(false, result.isMatch());
        assertEquals(true, result.isStrokeBackwards());
    }

    @Test
    void testSecondStrokeFailsOnFirst() {
        Character c = makeTwoStrokeChar();
        List<Point> secondStrokePoints = c.getStrokes().get(1).getPoints();
        StrokeMatcher.MatchResult result = StrokeMatcher.checkMatch(secondStrokePoints, c, 0, 1.0);
        assertFalse(result.isMatch(), "Drawing second stroke's points should not match first stroke");
    }

    @Test
    void testQuizProgressionWithNoise() {
        Character c = makeTwoStrokeChar();
        com.hanziwriter.model.state.RenderState.Options opts = new com.hanziwriter.model.state.RenderState.Options();
        com.hanziwriter.model.state.RenderState rs = new com.hanziwriter.model.state.RenderState(c, opts);
        Quiz quiz = new Quiz(c, rs);

        List<Integer> correctStrokes = new ArrayList<>();
        List<Integer> mistakeStrokes = new ArrayList<>();
        boolean[] completed = {false};

        Quiz.QuizOptions qOpts = new Quiz.QuizOptions();
        qOpts.leniency = 5.0;
        qOpts.onCorrectStroke = result -> correctStrokes.add(result.strokeNum);
        qOpts.onMistake = result -> mistakeStrokes.add(result.strokeNum);
        qOpts.onComplete = result -> completed[0] = true;
        quiz.start(qOpts);

        for (int s = 0; s < c.getStrokeCount(); s++) {
            Stroke stroke = c.getStrokes().get(s);
            List<Point> basePoints = stroke.getPoints();
            List<Point> drawn = addNoise(interpolate(basePoints, 50), 20);

            quiz.startUserStroke(drawn.get(0));
            for (int p = 1; p < drawn.size(); p++) {
                quiz.continueUserStroke(drawn.get(p));
            }

            boolean[] checkResult = {false};
            quiz.endUserStroke(result -> checkResult[0] = result.isCorrect);
            assertTrue(checkResult[0], "Stroke " + s + " should be accepted with leniency 5.0");
        }
        assertEquals(c.getStrokeCount(), correctStrokes.size(),
                     "All strokes should be accepted");
        assertTrue(completed[0], "Quiz should complete");
    }

    @Test
    void testQuizRejectsWrongStroke() {
        Character c = makeTwoStrokeChar();
        com.hanziwriter.model.state.RenderState.Options opts = new com.hanziwriter.model.state.RenderState.Options();
        com.hanziwriter.model.state.RenderState rs = new com.hanziwriter.model.state.RenderState(c, opts);
        Quiz quiz = new Quiz(c, rs);

        int[] mistakeCount = {0};
        Quiz.QuizOptions qOpts = new Quiz.QuizOptions();
        qOpts.leniency = 1.0;
        qOpts.onMistake = result -> mistakeCount[0]++;
        quiz.start(qOpts);

        List<Point> wrongPoints = Arrays.asList(
            new Point(100, 600), new Point(200, 700), new Point(300, 800)
        );
        quiz.startUserStroke(wrongPoints.get(0));
        for (int p = 1; p < wrongPoints.size(); p++) {
            quiz.continueUserStroke(wrongPoints.get(p));
        }

        boolean[] resultCorrect = {true};
        quiz.endUserStroke(result -> resultCorrect[0] = result.isCorrect);
        assertFalse(resultCorrect[0], "Random stroke should NOT match stroke 0 at leniency 1.0");
        assertEquals(1, mistakeCount[0], "Mistake should be counted");
    }
}
