package com.hanziwriter.ui;

import com.hanziwriter.io.CharacterParser;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.geometry.Point;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.List;

class HanziWriterPanelTest {

    private HanziWriterPanel panel;
    private Character testChar;
    private Random rng;

    @BeforeEach
    void setUp() throws Exception {
        rng = new Random(42);
        panel = new HanziWriterPanel();
        panel.setPanelSize(400, 400);
        panel.setBackground(java.awt.Color.WHITE);

        JFrame frame = new JFrame();
        frame.setLayout(new BorderLayout());
        frame.add(panel, BorderLayout.CENTER);
        frame.pack();
        SwingUtilities.invokeAndWait(() -> {});

        testChar = CharacterParser.loadFromFile("一", "data/u4e00.json");
        panel.loadCharacter(testChar);
    }

    private void dispatchMousePress(int x, int y) {
        Component target = panel;
        MouseEvent evt = new MouseEvent(
            target, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
            0, x, y, 1, false
        );
        target.dispatchEvent(evt);
    }

    private void dispatchMouseDrag(int x, int y) {
        Component target = panel;
        MouseEvent evt = new MouseEvent(
            target, MouseEvent.MOUSE_DRAGGED, System.currentTimeMillis(),
            0, x, y, 0, false
        );
        target.dispatchEvent(evt);
    }

    private void dispatchMouseRelease(int x, int y) {
        Component target = panel;
        MouseEvent evt = new MouseEvent(
            target, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
            0, x, y, 1, false
        );
        target.dispatchEvent(evt);
    }

    private Point internalToScreen(Point p) {
        return panel.transformPoint(p);
    }

    @Test
    @Tag("requires-gui")
    void testLoadCharacter() {
        assertNotNull(panel.getCharacter());
        assertEquals("一", panel.getCharacter().getSymbol());
    }

    @Test
    @Tag("requires-gui")
    void testShowCharacter() {
        panel.showCharacter(0);
        assertEquals(1.0, panel.getRenderState().getMainOpacity(), 0.001);
        assertNotNull(panel.getCharacter());
    }

    @Test
    @Tag("requires-gui")
    void testHideCharacter() {
        panel.hideCharacter(0);
        assertEquals(0.0, panel.getRenderState().getMainOpacity(), 0.001);
    }

    @Test
    @Tag("requires-gui")
    void testMousePressBeginsDrawing() {
        Point screenPt = internalToScreen(new Point(300, 450));
        dispatchMousePress((int) screenPt.x, (int) screenPt.y);
        assertTrue(panel.isDrawing());
        assertEquals(1, panel.getCurrentStrokePoints().size());
        dispatchMouseRelease((int) screenPt.x, (int) screenPt.y);
    }

    @Test
    @Tag("requires-gui")
    void testMouseDragAddsPoints() throws Exception {
        Point startScreen = internalToScreen(new Point(200, 450));
        Point endScreen = internalToScreen(new Point(700, 450));

        dispatchMousePress((int) startScreen.x, (int) startScreen.y);

        SwingUtilities.invokeAndWait(() -> {
            for (int i = 1; i <= 10; i++) {
                double t = i / 10.0;
                int x = (int) (startScreen.x + (endScreen.x - startScreen.x) * t);
                int y = (int) (startScreen.y + (endScreen.y - startScreen.y) * t);
                dispatchMouseDrag(x, y);
            }
        });

        assertTrue(panel.getCurrentStrokePoints().size() > 1,
            "Drag should add multiple points (got " + panel.getCurrentStrokePoints().size() + ")");
        dispatchMouseRelease((int) endScreen.x, (int) endScreen.y);
    }

    @Test
    @Tag("requires-gui")
    void testQuizWithSimulatedMouse() throws Exception {
        panel.startSingleCharQuiz();

        double[][] strokeSegments = {
            {200, 450, 824, 450}
        };

        for (double[] seg : strokeSegments) {
            double sx = seg[0], sy = seg[1], ex = seg[2], ey = seg[3];

            Point startScreen = internalToScreen(new Point(sx, sy));
            Point endScreen = internalToScreen(new Point(ex, ey));

            int steps = 15;
            dispatchMousePress((int) startScreen.x, (int) startScreen.y);

            for (int i = 1; i <= steps; i++) {
                double t = (double) i / steps;
                int noiseX = rng.nextInt(5) - 2;
                int noiseY = rng.nextInt(5) - 2;
                int x = (int) (startScreen.x + (endScreen.x - startScreen.x) * t) + noiseX;
                int y = (int) (startScreen.y + (endScreen.y - startScreen.y) * t) + noiseY;
                int finalI = i;
                SwingUtilities.invokeAndWait(() -> dispatchMouseDrag(x, y));
            }

            dispatchMouseRelease((int) endScreen.x, (int) endScreen.y);
            Thread.sleep(50);
        }

        assertFalse(panel.getQuiz().isActive(), "Quiz should be complete after all strokes");
    }

    @Test
    @Tag("requires-gui")
    void testQuizShowsCompletedStrokes() throws Exception {
        panel.startSingleCharQuiz();

        Point startScreen = internalToScreen(new Point(200, 450));
        Point endScreen = internalToScreen(new Point(824, 450));

        dispatchMousePress((int) startScreen.x, (int) startScreen.y);
        for (int i = 1; i <= 20; i++) {
            double t = i / 20.0;
            int x = (int) (startScreen.x + (endScreen.x - startScreen.x) * t);
            int y = (int) (startScreen.y + (endScreen.y - startScreen.y) * t);
            dispatchMouseDrag(x, y);
        }
        dispatchMouseRelease((int) endScreen.x, (int) endScreen.y);
        Thread.sleep(50);

        assertFalse(panel.getQuiz().isActive(), "Single-stroke char quiz should complete");
    }
}
