package com.hanziwriter.model.quiz;

import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.geometry.Point;
import com.hanziwriter.model.state.RenderState;

import java.util.*;
import java.util.function.Consumer;

public class Quiz {
    private final Character character;
    private final RenderState renderState;

    private int currentStrokeIndex = 0;
    private int mistakesOnStroke = 0;
    private int totalMistakes = 0;
    private boolean isActive = false;

    private UserStroke currentUserStroke;
    private final List<Integer> userStrokeIds = new ArrayList<>();
    private int strokeIdCounter = 0;
    private QuizOptions options;

    public Quiz(Character character, RenderState renderState) {
        this.character = character;
        this.renderState = renderState;
    }

    public void start(QuizOptions options) {
        this.options = options;
        this.userStrokeIds.clear();
        this.isActive = true;
        this.currentStrokeIndex = 0;
        this.mistakesOnStroke = 0;
        this.totalMistakes = 0;

        renderState.setMainOpacity(1.0);
        renderState.setHighlightOpacity(1.0);
        for (int i = 0; i < character.getStrokeCount(); i++) {
            renderState.setStrokeOpacity("main", String.valueOf(i), i < currentStrokeIndex ? 1.0 : 0.0);
            renderState.setStrokeDisplayPortion("main", String.valueOf(i), 1.0);
            renderState.setStrokeOpacity("highlight", String.valueOf(i), 0.0);
            renderState.setStrokeDisplayPortion("highlight", String.valueOf(i), 1.0);
        }
    }

    public void cancel() {
        isActive = false;
        currentUserStroke = null;
        userStrokeIds.clear();
    }

    public UserStrokeResult startUserStroke(Point externalPoint) {
        if (!isActive) return null;
        if (currentUserStroke != null) {
            endUserStroke(null);
        }
        int strokeId = ++strokeIdCounter;
        currentUserStroke = new UserStroke(strokeId, externalPoint);
        userStrokeIds.add(strokeId);
        return new UserStrokeResult(strokeId, true);
    }

    public void continueUserStroke(Point externalPoint) {
        if (currentUserStroke == null) return;
        currentUserStroke.addPoint(externalPoint);
    }

    public void endUserStroke() {
        endUserStroke(null);
    }

    public void endUserStroke(Consumer<QuizResult> callback) {
        if (currentUserStroke == null) return;
        if (currentUserStroke.getPoints().size() == 1) {
            currentUserStroke = null;
            return;
        }

        Stroke currentStroke = character.getStrokes().get(currentStrokeIndex);

        StrokeMatcher.MatchResult matchResult = StrokeMatcher.checkMatch(
            currentUserStroke.getPoints(),
            character,
            currentStrokeIndex,
            options != null ? options.leniency : 1.0
        );

        boolean acceptBackwards = options != null && options.acceptBackwardsStrokes;
        boolean isAccepted = matchResult.isMatch() ||
            (matchResult.isStrokeBackwards() && acceptBackwards);

        if (!isAccepted) {
            mistakesOnStroke++;
            totalMistakes++;
        }

        QuizResult result = new QuizResult();
        result.character = character.getSymbol();
        result.strokeNum = currentStrokeIndex;
        result.mistakesOnStroke = mistakesOnStroke;
        result.totalMistakes = totalMistakes;
        result.strokesRemaining = character.getStrokeCount() - currentStrokeIndex - (isAccepted ? 1 : 0);
        result.isCorrect = isAccepted;
        result.isBackwards = matchResult.isStrokeBackwards();

        if (isAccepted) {
            renderState.setStrokeOpacity("main", String.valueOf(currentStrokeIndex), 1.0);
            renderState.setStrokeDisplayPortion("main", String.valueOf(currentStrokeIndex), 1.0);

            currentStrokeIndex++;
            mistakesOnStroke = 0;

            if (currentStrokeIndex >= character.getStrokeCount()) {
                isActive = false;
                if (options != null && options.onComplete != null) {
                    options.onComplete.accept(result);
                }
            }

            if (options != null && options.onCorrectStroke != null) {
                options.onCorrectStroke.accept(result);
            }
        } else {
            if (options != null && options.onMistake != null) {
                options.onMistake.accept(result);
            }
            if (options != null && options.showHintAfterMisses != null
                    && mistakesOnStroke >= options.showHintAfterMisses) {
                renderState.setStrokeOpacity("highlight", String.valueOf(currentStrokeIndex), 1.0);
            }
        }

        currentUserStroke = null;
        if (callback != null) {
            callback.accept(result);
        }
    }

    public boolean isActive() {
        return isActive;
    }

    public int getCurrentStrokeIndex() {
        return currentStrokeIndex;
    }

    public UserStroke getCurrentUserStroke() {
        return currentUserStroke;
    }

    public Character getCharacter() {
        return character;
    }

    public RenderState getRenderState() {
        return renderState;
    }

    public static class UserStroke {
        private final int id;
        private final List<Point> points;

        public UserStroke(int id, Point startPoint) {
            this.id = id;
            this.points = new ArrayList<>();
            this.points.add(startPoint);
        }

        public void addPoint(Point point) {
            points.add(point);
        }

        public int getId() {
            return id;
        }

        public List<Point> getPoints() {
            return points;
        }
    }

    public static class UserStrokeResult {
        public final int strokeId;
        public final boolean started;

        public UserStrokeResult(int strokeId, boolean started) {
            this.strokeId = strokeId;
            this.started = started;
        }
    }

    public static class QuizResult {
        public String character;
        public int strokeNum;
        public int mistakesOnStroke;
        public int totalMistakes;
        public int strokesRemaining;
        public boolean isCorrect;
        public boolean isBackwards;
    }

    public static class QuizOptions {
        public double leniency = 1.0;
        public double strokeFadeDuration = 1000;
        public double drawingFadeDuration = 300;
        public boolean acceptBackwardsStrokes = false;
        public Integer showHintAfterMisses = 3;
        public Consumer<QuizResult> onCorrectStroke;
        public Consumer<QuizResult> onMistake;
        public Consumer<QuizResult> onComplete;
    }
}
