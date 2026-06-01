package com.hanziwriter.ui;

import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;
import com.hanziwriter.model.quiz.Quiz;
import com.hanziwriter.model.state.Color;
import com.hanziwriter.model.state.RenderState;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.GeneralPath;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class HanziWriterPanel extends JPanel {
    private Character character;
    private RenderState renderState;
    private Quiz quiz;

    private double width = 400;
    private double height = 400;
    private double padding = 20;
    private double scale = 1.0;
    private double xOffset = 0;
    private double yOffset = 0;

    private List<Point> currentStrokePoints = new ArrayList<>();
    private boolean isDrawing = false;

    private Consumer<String> statusConsumer;

    private List<Character> quizCharacters;
    private int currentQuizCharIndex;
    private List<CharQuizResult> sessionResults;
    private Consumer<List<CharQuizResult>> onQuizSessionComplete;

    public static class CharQuizResult {
        public String character;
        public int totalStrokes;
        public int correctStrokes;
    }

    private static final double[] CHARACTER_BOUNDS = {0, -124, 1024, 900};

    public HanziWriterPanel() {
        setBackground(java.awt.Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleMousePressed(e);
            }
            @Override
            public void mouseReleased(MouseEvent e) {
                handleMouseReleased(e);
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                handleMouseDragged(e);
            }
        });
    }

    public void loadCharacter(Character character) {
        this.character = character;
        RenderState.Options options = new RenderState.Options();
        this.renderState = new RenderState(character, options);
        this.quiz = new Quiz(character, renderState);
        calculateTransform();
        repaint();
    }

    public Character getCharacter() { return character; }
    public RenderState getRenderState() { return renderState; }
    public Quiz getQuiz() { return quiz; }
    public boolean isDrawing() { return isDrawing; }
    public List<Point> getCurrentStrokePoints() { return currentStrokePoints; }

    private void calculateTransform() {
        double preScaledWidth = CHARACTER_BOUNDS[2] - CHARACTER_BOUNDS[0];
        double preScaledHeight = CHARACTER_BOUNDS[3] - CHARACTER_BOUNDS[1];
        double effectiveWidth = width - 2 * padding;
        double effectiveHeight = height - 2 * padding;
        double scaleX = effectiveWidth / preScaledWidth;
        double scaleY = effectiveHeight / preScaledHeight;
        scale = Math.min(scaleX, scaleY);
        xOffset = -CHARACTER_BOUNDS[0] * scale + padding + (effectiveWidth - scale * preScaledWidth) / 2;
        yOffset = -CHARACTER_BOUNDS[1] * scale + padding + (effectiveHeight - scale * preScaledHeight) / 2;
    }

    public Point transformPoint(Point p) {
        return new Point(
            p.x * scale + xOffset,
            height - (p.y * scale + yOffset)
        );
    }

    public Point convertExternalPoint(Point external) {
        return new Point(
            (external.x - xOffset) / scale,
            (height - external.y - yOffset) / scale
        );
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (character == null) return;
        drawOutline(g2);
        drawCharacter(g2);
        drawHighlight(g2);
        drawUserStroke(g2);
    }

    private void drawOutline(Graphics2D g2) {
        double opacity = renderState.getOutlineOpacity();
        if (opacity <= 0) return;
        g2.setColor(new java.awt.Color(
                renderState.getOutlineColor().getR(),
                renderState.getOutlineColor().getG(),
                renderState.getOutlineColor().getB(),
                (int) (opacity * 255)
        ));
        g2.setStroke(new BasicStroke(2));
        for (int i = 0; i < character.getStrokeCount(); i++) {
            Stroke stroke = character.getStrokes().get(i);
            RenderState.StrokeState state = renderState.getOutlineStrokes().get(String.valueOf(i));
            if (state != null && state.getOpacity() > 0) {
                drawStroke(g2, stroke.getPoints(), state.getOpacity(), 2);
            }
        }
    }

    private void drawCharacter(Graphics2D g2) {
        double opacity = renderState.getMainOpacity();
        if (opacity <= 0) return;
        for (int i = 0; i < character.getStrokeCount(); i++) {
            Stroke stroke = character.getStrokes().get(i);
            RenderState.StrokeState state = renderState.getMainStrokes().get(String.valueOf(i));
            if (state != null && state.getOpacity() > 0) {
                Color strokeColor = stroke.isInRadical() && renderState.getRadicalColor() != null
                    ? renderState.getRadicalColor()
                    : renderState.getStrokeColor();
                int strokeWidth = 20;
                g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(strokeColor.toAwtColor());
                drawStrokeWithPortion(g2, stroke.getPoints(), state.getDisplayPortion());
            }
        }
    }

    private void drawHighlight(Graphics2D g2) {
        double opacity = renderState.getHighlightOpacity();
        if (opacity <= 0) return;
        for (int i = 0; i < character.getStrokeCount(); i++) {
            Stroke stroke = character.getStrokes().get(i);
            RenderState.StrokeState state = renderState.getHighlightStrokes().get(String.valueOf(i));
            if (state != null && state.getOpacity() > 0) {
                Color hc = renderState.getHighlightColor();
                double alpha = opacity * state.getOpacity() * hc.getA();
                int strokeWidth = 25;
                g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new java.awt.Color(hc.getR(), hc.getG(), hc.getB(), (int) (alpha * 255)));
                drawStrokeWithPortion(g2, stroke.getPoints(), state.getDisplayPortion());
            }
        }
    }

    private void drawUserStroke(Graphics2D g2) {
        if (currentStrokePoints.isEmpty()) return;
        Color drawingColor = renderState.getDrawingColor();
        g2.setColor(drawingColor.toAwtColor());
        int strokeWidth = (int) renderState.getDrawingWidth();
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawStroke(g2, currentStrokePoints, 1.0, strokeWidth);
    }

    private void drawStroke(Graphics2D g2, List<Point> points, double opacity, int strokeWidth) {
        if (points.size() < 2) return;
        GeneralPath path = new GeneralPath();
        Point first = transformPoint(points.get(0));
        path.moveTo(first.x, first.y);
        for (int i = 1; i < points.size(); i++) {
            Point p = transformPoint(points.get(i));
            path.lineTo(p.x, p.y);
        }
        Composite saved = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacity));
        g2.draw(path);
        g2.setComposite(saved);
    }

    private void drawStrokeWithPortion(Graphics2D g2, List<Point> points, double portion) {
        if (points.size() < 2 || portion <= 0) return;
        double totalLength = GeometryUtils.length(points);
        double targetLength = totalLength * portion;
        if (targetLength <= 0) return;
        double currentLength = 0;
        GeneralPath path = new GeneralPath();
        Point first = transformPoint(points.get(0));
        path.moveTo(first.x, first.y);
        Point lastPoint = points.get(0);
        for (int i = 1; i < points.size(); i++) {
            Point p = points.get(i);
            Point tp = transformPoint(p);
            double segLen = GeometryUtils.distance(p, lastPoint);
            if (currentLength + segLen <= targetLength) {
                path.lineTo(tp.x, tp.y);
                currentLength += segLen;
            } else {
                double remaining = targetLength - currentLength;
                Point extended = GeometryUtils.extendPointOnLine(lastPoint, p, remaining);
                Point tex = transformPoint(extended);
                path.lineTo(tex.x, tex.y);
                break;
            }
            lastPoint = points.get(i);
        }
        g2.draw(path);
    }

    void handleMousePressed(MouseEvent e) {
        if (character == null) return;
        Point mousePoint = new Point(e.getX(), e.getY());
        Point charPoint = convertExternalPoint(mousePoint);
        isDrawing = true;
        currentStrokePoints.clear();
        currentStrokePoints.add(charPoint);
        if (quiz != null) quiz.startUserStroke(charPoint);
        repaint();
    }

    void handleMouseDragged(MouseEvent e) {
        if (!isDrawing || character == null) return;
        Point mousePoint = new Point(e.getX(), e.getY());
        Point charPoint = convertExternalPoint(mousePoint);
        if (!currentStrokePoints.isEmpty()) {
            Point lastPoint = currentStrokePoints.get(currentStrokePoints.size() - 1);
            if (GeometryUtils.distance(charPoint, lastPoint) < 2) return;
        }
        currentStrokePoints.add(charPoint);
        if (quiz != null) quiz.continueUserStroke(charPoint);
        repaint();
    }

    void handleMouseReleased(MouseEvent e) {
        if (!isDrawing || character == null) return;
        isDrawing = false;
        if (quiz != null) {
            quiz.endUserStroke(result -> SwingUtilities.invokeLater(this::repaint));
        }
        currentStrokePoints.clear();
        repaint();
    }

    public void showCharacter(double duration) {
        if (renderState == null || character == null) return;
        renderState.setMainOpacity(1.0);
        for (int i = 0; i < character.getStrokeCount(); i++) {
            renderState.setStrokeOpacity("main", String.valueOf(i), 1.0);
            renderState.setStrokeDisplayPortion("main", String.valueOf(i), 1.0);
        }
        repaint();
    }

    public void hideCharacter(double duration) {
        if (renderState == null || character == null) return;
        renderState.setMainOpacity(0.0);
        repaint();
    }

    public void animateCharacter() {
        if (renderState == null || character == null) return;
        renderState.setMainOpacity(1.0);
        for (int i = 0; i < character.getStrokeCount(); i++) {
            renderState.setStrokeOpacity("main", String.valueOf(i), 0.0);
            renderState.setStrokeDisplayPortion("main", String.valueOf(i), 1.0);
        }
        repaint();
        for (int i = 0; i < character.getStrokeCount(); i++) {
            final int strokeIndex = i;
            javax.swing.Timer timer = new javax.swing.Timer(500 * i, e -> {
                renderState.setStrokeOpacity("main", String.valueOf(strokeIndex), 1.0);
                renderState.setStrokeDisplayPortion("main", String.valueOf(strokeIndex), 0.0);
                repaint();
                javax.swing.Timer animTimer = new javax.swing.Timer(30, null);
                final double[] portion = {0};
                animTimer.addActionListener(ae -> {
                    portion[0] += 0.05;
                    if (portion[0] >= 1.0) {
                        portion[0] = 1.0;
                        renderState.setStrokeDisplayPortion("main", String.valueOf(strokeIndex), 1.0);
                        ((javax.swing.Timer) ae.getSource()).stop();
                    } else {
                        renderState.setStrokeDisplayPortion("main", String.valueOf(strokeIndex), portion[0]);
                    }
                    repaint();
                });
                animTimer.start();
            });
            timer.setRepeats(false);
            timer.start();
        }
    }

    public void setStatusConsumer(Consumer<String> statusConsumer) {
        this.statusConsumer = statusConsumer;
    }

    public void startSingleCharQuiz() {
        if (quiz == null) return;
        Quiz.QuizOptions options = buildQuizOptions();
        quiz.start(options);
        repaint();
    }

    public void startQuizSession(List<Character> characters, Consumer<List<CharQuizResult>> onComplete) {
        this.quizCharacters = new ArrayList<>(characters);
        this.currentQuizCharIndex = 0;
        this.sessionResults = new ArrayList<>();
        this.onQuizSessionComplete = onComplete;
        advanceToNextQuizChar();
    }

    private void advanceToNextQuizChar() {
        if (currentQuizCharIndex >= quizCharacters.size()) {
            if (onQuizSessionComplete != null) {
                onQuizSessionComplete.accept(sessionResults);
            }
            return;
        }

        Character next = quizCharacters.get(currentQuizCharIndex);
        loadCharacter(next);
        Quiz.QuizOptions opts = buildQuizOptions();
        opts.onComplete = result -> {
            int total = character.getStrokeCount();
            int correct = total - result.totalMistakes;
            if (correct < 0) correct = 0;

            CharQuizResult cr = new CharQuizResult();
            cr.character = next.getSymbol();
            cr.totalStrokes = total;
            cr.correctStrokes = correct;
            sessionResults.add(cr);

            showCharacter(0);

            javax.swing.Timer timer = new javax.swing.Timer(500, e -> {
                currentQuizCharIndex++;
                advanceToNextQuizChar();
            });
            timer.setRepeats(false);
            timer.start();
        };
        quiz.start(opts);
        repaint();
    }

    private Quiz.QuizOptions buildQuizOptions() {
        Quiz.QuizOptions options = new Quiz.QuizOptions();
        options.leniency = 1.0;
        options.onCorrectStroke = result -> {
            System.out.println("  Correct stroke #" + result.strokeNum);
            if (statusConsumer != null) statusConsumer.accept("");
        };
        options.onMistake = result -> {
            System.out.println("  Mistake on stroke #" + result.strokeNum);
            if (result.isBackwards && statusConsumer != null) {
                statusConsumer.accept("Wrong direction");
            } else if (statusConsumer != null) {
                statusConsumer.accept("Incorrect stroke");
            }
        };
        return options;
    }

    public void setPanelSize(int w, int h) {
        this.width = w;
        this.height = h;
        calculateTransform();
        setPreferredSize(new Dimension(w, h));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension((int) width, (int) height);
    }
}
