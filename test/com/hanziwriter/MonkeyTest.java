package com.hanziwriter;

import com.hanziwriter.io.CharacterParser;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;
import com.hanziwriter.model.quiz.Quiz;
import com.hanziwriter.model.state.RenderState;

import java.io.File;
import java.util.*;
import java.util.function.Consumer;

/**
 * Monkey test: loads every character from the data folder,
 * simulates drawing each stroke with noise, and verifies
 * the quiz progresses through all strokes.
 */
public class MonkeyTest {

    private static final Random RNG = new Random(12345);

    public static void main(String[] args) {
        System.out.println("=== HanziWriter Monkey Test ===\n");

        File dataDir = new File("data");
        if (!dataDir.isDirectory()) {
            dataDir = new File("../data");
        }
        if (!dataDir.isDirectory()) {
            System.err.println("Cannot find data/ directory");
            System.exit(1);
        }

        File[] charFiles = dataDir.listFiles((dir, name) ->
            name.endsWith(".json") && !name.equals("all.json"));

        if (charFiles == null || charFiles.length == 0) {
            System.err.println("No character JSON files found in " + dataDir.getAbsolutePath());
            System.exit(1);
        }

        System.out.println("Found " + charFiles.length + " character files\n");

        int passed = 0, failed = 0, errors = 0;
        List<String> failures = new ArrayList<>();

        for (int idx = 0; idx < charFiles.length; idx++) {
            File f = charFiles[idx];
            String symbol = f.getName().replace(".json", "");

            if (symbol.startsWith("u") && symbol.length() > 1) {
                try {
                    String hex = symbol.substring(1);
                    symbol = String.valueOf((char) Integer.parseInt(hex, 16));
                } catch (NumberFormatException ignored) {
                }
            }

            if ((idx + 1) % 500 == 0) {
                System.out.printf("Progress: %d/%d (%d passed, %d failed, %d errors)%n",
                    idx + 1, charFiles.length, passed, failed, errors);
            }

            try {
                Character character = CharacterParser.loadFromFile(symbol, f.getAbsolutePath());

                RenderState.Options opts = new RenderState.Options();
                RenderState rs = new RenderState(character, opts);
                Quiz quiz = new Quiz(character, rs);

                boolean ok = testCharacter(quiz, character);
                if (ok) passed++;
                else { failed++; failures.add(symbol); }
            } catch (Exception e) {
                errors++;
            }
        }

        System.out.println("\n=== Monkey Test Results ===");
        System.out.println("Total:  " + (passed + failed + errors));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Errors: " + errors);

        if (!failures.isEmpty()) {
            System.out.println("\nFailures (" + Math.min(failures.size(), 20) + " shown):");
            for (int i = 0; i < Math.min(failures.size(), 20); i++) {
                System.out.println("  - " + failures.get(i));
            }
        }

        if (failed > 0 || errors > 0) System.exit(1);
        System.out.println("All characters passed!");
    }

    private static boolean testCharacter(Quiz quiz, Character character) {
        Quiz.QuizOptions qOpts = new Quiz.QuizOptions();
        qOpts.leniency = 8.0;
        qOpts.acceptBackwardsStrokes = true;
        quiz.start(qOpts);

        if (!quiz.isActive()) return false;

        List<Stroke> strokes = character.getStrokes();

        for (int s = 0; s < strokes.size(); s++) {
            if (!quiz.isActive() && s < strokes.size() - 1) return false;

            Stroke stroke = strokes.get(s);
            List<Point> medianPoints = stroke.getPoints();
            if (medianPoints.size() < 2) continue;

            List<Point> drawnPoints = generateDrawPoints(medianPoints, 30, 25.0);

            quiz.startUserStroke(drawnPoints.get(0));
            for (int p = 1; p < drawnPoints.size(); p++) {
                quiz.continueUserStroke(drawnPoints.get(p));
            }

            boolean[] accepted = {false};
            quiz.endUserStroke(result -> accepted[0] = result.isCorrect);
            if (!accepted[0]) return false;
        }
        return true;
    }

    private static List<Point> generateDrawPoints(List<Point> medians, int numPoints, double maxNoise) {
        List<Point> result = new ArrayList<>();
        double totalLen = GeometryUtils.length(medians);
        if (totalLen == 0) return medians;

        double step = totalLen / (numPoints - 1);
        result.add(addNoise(medians.get(0), maxNoise));

        int segIdx = 0;
        double accumulated = 0;
        for (int i = 1; i < numPoints - 1; i++) {
            double target = i * step;
            while (segIdx < medians.size() - 1) {
                double segLen = GeometryUtils.distance(medians.get(segIdx), medians.get(segIdx + 1));
                if (accumulated + segLen >= target) break;
                accumulated += segLen;
                segIdx++;
            }
            if (segIdx >= medians.size() - 1) {
                result.add(addNoise(medians.get(medians.size() - 1), maxNoise));
                continue;
            }
            Point from = medians.get(segIdx);
            Point to = medians.get(segIdx + 1);
            double segLen = GeometryUtils.distance(from, to);
            double remaining = target - accumulated;
            double t = segLen > 0 ? remaining / segLen : 0;
            t = Math.min(1, Math.max(0, t));
            result.add(addNoise(new Point(
                from.x + (to.x - from.x) * t,
                from.y + (to.y - from.y) * t
            ), maxNoise));
        }

        result.add(addNoise(medians.get(medians.size() - 1), maxNoise));
        return result;
    }

    private static Point addNoise(Point p, double maxOffset) {
        return new Point(
            p.x + (RNG.nextDouble() - 0.5) * 2 * maxOffset,
            p.y + (RNG.nextDouble() - 0.5) * 2 * maxOffset
        );
    }
}
