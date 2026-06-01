package com.hanziwriter.model.character;

import java.util.List;

public class Character {
    private final String symbol;
    private final List<Stroke> strokes;

    public Character(String symbol, List<Stroke> strokes) {
        this.symbol = symbol;
        this.strokes = strokes;
    }

    public String getSymbol() {
        return symbol;
    }

    public List<Stroke> getStrokes() {
        return strokes;
    }

    public int getStrokeCount() {
        return strokes.size();
    }
}
