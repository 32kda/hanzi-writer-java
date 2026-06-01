package com.hanziwriter.model.state;

import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;

import java.util.*;
import java.util.function.Consumer;

public class RenderState {
    private final Map<String, StrokeState> mainStrokes = new HashMap<>();
    private final Map<String, StrokeState> outlineStrokes = new HashMap<>();
    private final Map<String, StrokeState> highlightStrokes = new HashMap<>();
    private final Map<String, Object> userStrokes = new HashMap<>();
    
    private Color drawingColor;
    private Color strokeColor;
    private Color outlineColor;
    private Color radicalColor;
    private Color highlightColor;
    
    private double mainOpacity = 1.0;
    private double outlineOpacity = 1.0;
    private double highlightOpacity = 1.0;
    
    private boolean showCharacter = true;
    private boolean showOutline = true;
    private double drawingWidth = 20;
    private double drawingFadeDuration = 300;
    
    private Consumer<RenderState> onStateChange;

    public RenderState(Character character, Options options) {
        this.drawingColor = options.drawingColor;
        this.strokeColor = options.strokeColor;
        this.outlineColor = options.outlineColor;
        this.radicalColor = options.radicalColor;
        this.highlightColor = options.highlightColor;
        this.showCharacter = options.showCharacter;
        this.showOutline = options.showOutline;
        this.drawingWidth = options.drawingWidth;
        this.drawingFadeDuration = options.drawingFadeDuration;
        
        for (int i = 0; i < character.getStrokeCount(); i++) {
            mainStrokes.put(String.valueOf(i), new StrokeState(1.0, 1.0));
            outlineStrokes.put(String.valueOf(i), new StrokeState(1.0, 1.0));
            highlightStrokes.put(String.valueOf(i), new StrokeState(0.0, 1.0));
        }
    }

    public void setOnStateChange(Consumer<RenderState> callback) {
        this.onStateChange = callback;
    }

    public void notifyStateChange() {
        if (onStateChange != null) {
            onStateChange.accept(this);
        }
    }

    public Map<String, StrokeState> getMainStrokes() {
        return mainStrokes;
    }

    public Map<String, StrokeState> getOutlineStrokes() {
        return outlineStrokes;
    }

    public Map<String, StrokeState> getHighlightStrokes() {
        return highlightStrokes;
    }

    public Map<String, Object> getUserStrokes() {
        return userStrokes;
    }

    public Color getDrawingColor() {
        return drawingColor;
    }

    public Color getStrokeColor() {
        return strokeColor;
    }

    public Color getOutlineColor() {
        return outlineColor;
    }

    public Color getRadicalColor() {
        return radicalColor;
    }

    public Color getHighlightColor() {
        return highlightColor;
    }

    public double getMainOpacity() {
        return mainOpacity;
    }

    public double getOutlineOpacity() {
        return outlineOpacity;
    }

    public double getHighlightOpacity() {
        return highlightOpacity;
    }

    public boolean isShowCharacter() {
        return showCharacter;
    }

    public boolean isShowOutline() {
        return showOutline;
    }

    public double getDrawingWidth() {
        return drawingWidth;
    }

    public double getDrawingFadeDuration() {
        return drawingFadeDuration;
    }

    public void setMainOpacity(double opacity) {
        this.mainOpacity = Math.max(0, Math.min(1, opacity));
    }

    public void setOutlineOpacity(double opacity) {
        this.outlineOpacity = Math.max(0, Math.min(1, opacity));
    }

    public void setHighlightOpacity(double opacity) {
        this.highlightOpacity = Math.max(0, Math.min(1, opacity));
    }

    public void setStrokeState(String layer, String strokeKey, double opacity, double displayPortion) {
        Map<String, StrokeState> strokes;
        switch (layer) {
            case "main":
                strokes = mainStrokes;
                break;
            case "outline":
                strokes = outlineStrokes;
                break;
            case "highlight":
                strokes = highlightStrokes;
                break;
            default:
                return;
        }
        
        if (opacity >= 0) {
            strokes.put(strokeKey, new StrokeState(opacity, strokes.get(strokeKey).getDisplayPortion()));
        }
        if (displayPortion >= 0) {
            StrokeState existing = strokes.get(strokeKey);
            strokes.put(strokeKey, new StrokeState(existing.getOpacity(), displayPortion));
        }
        
        notifyStateChange();
    }

    public void setStrokeOpacity(String layer, String strokeKey, double opacity) {
        Map<String, StrokeState> strokes;
        switch (layer) {
            case "main":
                strokes = mainStrokes;
                break;
            case "outline":
                strokes = outlineStrokes;
                break;
            case "highlight":
                strokes = highlightStrokes;
                break;
            default:
                return;
        }
        
        StrokeState existing = strokes.get(strokeKey);
        if (existing != null) {
            strokes.put(strokeKey, new StrokeState(opacity, existing.getDisplayPortion()));
        } else {
            strokes.put(strokeKey, new StrokeState(opacity, 1.0));
        }
        
        notifyStateChange();
    }

    public void setStrokeDisplayPortion(String layer, String strokeKey, double displayPortion) {
        Map<String, StrokeState> strokes;
        switch (layer) {
            case "main":
                strokes = mainStrokes;
                break;
            case "outline":
                strokes = outlineStrokes;
                break;
            case "highlight":
                strokes = highlightStrokes;
                break;
            default:
                return;
        }
        
        StrokeState existing = strokes.get(strokeKey);
        if (existing != null) {
            strokes.put(strokeKey, new StrokeState(existing.getOpacity(), displayPortion));
        } else {
            strokes.put(strokeKey, new StrokeState(0, displayPortion));
        }
        
        notifyStateChange();
    }

    public static class StrokeState {
        private final double opacity;
        private final double displayPortion;

        public StrokeState(double opacity, double displayPortion) {
            this.opacity = opacity;
            this.displayPortion = displayPortion;
        }

        public double getOpacity() {
            return opacity;
        }

        public double getDisplayPortion() {
            return displayPortion;
        }
    }

    public static class Options {
        public Color drawingColor = new Color(161, 197, 255);
        public Color strokeColor = new Color(34, 34, 34);
        public Color outlineColor = new Color(194, 194, 194);
        public Color radicalColor = new Color(34, 34, 34);
        public Color highlightColor = new Color(255, 0, 0, 0.5);
        
        public boolean showCharacter = true;
        public boolean showOutline = true;
        public double drawingWidth = 20;
        public double drawingFadeDuration = 300;
    }
}
