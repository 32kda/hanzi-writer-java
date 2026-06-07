package com.hanziwriter.ui;

import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.GeometryUtils;
import com.hanziwriter.model.geometry.Point;
import com.hanziwriter.model.quiz.Quiz;
import com.hanziwriter.model.state.Color;
import com.hanziwriter.model.state.RenderState;
import com.hanziwriter.ui.render.PolylineStrokeRenderer;
import com.hanziwriter.ui.render.StrokeRenderer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.GeneralPath;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class HanziWriterPanel extends JPanel {
    private static final int PADDING = 20;

    private Character character;
    private RenderState renderState;
    private Quiz quiz;

    private double width = 400;
    private double height = 400;
    private double scale = 1.0;
    private double xOffset = 0;
    private double yOffset = 0;

    private StrokeRenderer strokeRenderer;

    private final List<Point> currentStrokePoints = new ArrayList<>();
    private boolean isDrawing = false;

    private Consumer<String> statusConsumer;

    private Consumer<Integer> onQuizCharacterChanged;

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
        this.strokeRenderer = new PolylineStrokeRenderer();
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
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                calculateTransform();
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
    public void setStrokeRenderer(StrokeRenderer renderer) { this.strokeRenderer = renderer; }
    public void setOnQuizCharacterChanged(Consumer<Integer> callback) { this.onQuizCharacterChanged = callback; }

    private void calculateTransform() {
        double w = getWidth() > 0 ? getWidth() : width;
        double h = getHeight() > 0 ? getHeight() : height;
        double preScaledWidth = CHARACTER_BOUNDS[2] - CHARACTER_BOUNDS[0];
        double preScaledHeight = CHARACTER_BOUNDS[3] - CHARACTER_BOUNDS[1];
        double effectiveWidth = w - 2 * PADDING;
        double effectiveHeight = h - 2 * PADDING;
        double scaleX = effectiveWidth / preScaledWidth;
        double scaleY = effectiveHeight / preScaledHeight;
        scale = Math.min(scaleX, scaleY);
        xOffset = -CHARACTER_BOUNDS[0] * scale + PADDING + (effectiveWidth - scale * preScaledWidth) / 2;
        yOffset = -CHARACTER_BOUNDS[1] * scale + PADDING + (effectiveHeight - scale * preScaledHeight) / 2;
    }

    public Point transformPoint(Point p) {
        double h = getHeight() > 0 ? getHeight() : height;
        return new Point(
            p.x * scale + xOffset,
            h - (p.y * scale + yOffset)
        );
    }

    public Point convertExternalPoint(Point external) {
        double h = getHeight() > 0 ? getHeight() : height;
        return new Point(
            (external.x - xOffset) / scale,
            (h - external.y - yOffset) / scale
        );
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawGuides(g2);
        if (character == null) return;
        drawOutline(g2);
        drawCharacter(g2);
        drawHighlight(g2);
        drawUserStroke(g2);
    }

    private void drawGuides(Graphics2D g2) {
        double w = getWidth();
        double h = getHeight();
        double cx = w / 2;
        double cy = h / 2;
        g2.setColor(new java.awt.Color(200, 200, 200));
        g2.setStroke(new BasicStroke(1));
        g2.drawLine((int) cx, 0, (int) cx, (int) h);
        g2.drawLine(0, (int) cy, (int) w, (int) cy);
        double diag = Math.min(w, h) * 0.35;
        g2.drawLine((int) (cx - diag), (int) (cy - diag), (int) (cx + diag), (int) (cy + diag));
        g2.drawLine((int) (cx + diag), (int) (cy - diag), (int) (cx - diag), (int) (cy + diag));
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
        for (int i = 0; i < character.getStrokeCount(); i++) {
            Stroke stroke = character.getStrokes().get(i);
            RenderState.StrokeState state = renderState.getOutlineStrokes().get(String.valueOf(i));
            if (state != null && state.getOpacity() > 0) {
                List<Point> outline = stroke.getOutlinePoints();
                if (outline != null) {
                    strokeRenderer.drawWhole(g2, transformPoints(outline), state.getOpacity(), 1);
                }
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
                g2.setColor(strokeColor.toAwtColor());
                List<Point> outline = stroke.getOutlinePoints();
                if (outline != null) {
                    strokeRenderer.drawPortion(g2, transformPoints(outline), state.getDisplayPortion());
                }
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
                g2.setColor(new java.awt.Color(hc.getR(), hc.getG(), hc.getB(), (int) (alpha * 255)));
                List<Point> outline = stroke.getOutlinePoints();
                if (outline != null) {
                    strokeRenderer.drawPortion(g2, transformPoints(outline), state.getDisplayPortion());
                }
            }
        }
    }

    private void drawUserStroke(Graphics2D g2) {
        if (currentStrokePoints.isEmpty()) return;
        Color drawingColor = renderState.getDrawingColor();
        g2.setColor(drawingColor.toAwtColor());
        int strokeWidth = (int) renderState.getDrawingWidth();
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        GeneralPath path = new GeneralPath();
        List<Point> screen = transformPoints(currentStrokePoints);
        path.moveTo(screen.get(0).x, screen.get(0).y);
        for (int i = 1; i < screen.size(); i++) {
            path.lineTo(screen.get(i).x, screen.get(i).y);
        }
        g2.draw(path);
    }

    private List<Point> transformPoints(List<Point> points) {
        List<Point> transformed = new ArrayList<>();
        for (Point p : points) {
            transformed.add(transformPoint(p));
        }
        return transformed;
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

    public void setOutlineVisible(boolean visible) {
        if (renderState != null) {
            renderState.setOutlineOpacity(visible ? 1.0 : 0.0);
            repaint();
        }
    }

    public boolean isQuizActive() {
        return quiz != null && quiz.isActive();
    }

    public void showCharacter() {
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
        if (onQuizCharacterChanged != null) {
            onQuizCharacterChanged.accept(currentQuizCharIndex);
        }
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

            showCharacter();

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
