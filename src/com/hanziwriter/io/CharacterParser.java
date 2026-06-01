package com.hanziwriter.io;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.character.Stroke;
import com.hanziwriter.model.geometry.Point;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class CharacterParser {
    private static final double[] DEFAULT_CHARACTER_BOUNDS = {0, -124, 1024, 900};

    public static class CharacterJson {
        public String character;
        public JsonArray strokes;
        public JsonArray medians;
        public JsonArray radStrokes;
    }

    public static Character parseFromJson(String symbol, String jsonString) {
        Gson gson = new Gson();
        JsonObject json = gson.fromJson(jsonString, JsonObject.class);
        
        JsonArray strokesArray = json.getAsJsonArray("strokes");
        JsonArray mediansArray = json.getAsJsonArray("medians");
        
        List<Stroke> strokes = new ArrayList<>();
        
        for (int i = 0; i < strokesArray.size(); i++) {
            String path = strokesArray.get(i).getAsString();
            
            JsonArray medianPoints = mediansArray.get(i).getAsJsonArray();
            List<Point> points = new ArrayList<>();
            
            for (JsonElement pointElem : medianPoints) {
                JsonArray pointArr = pointElem.getAsJsonArray();
                double x = pointArr.get(0).getAsDouble();
                double y = pointArr.get(1).getAsDouble();
                points.add(new Point(x, y));
            }
            
            boolean isInRadical = false;
            if (json.has("radStrokes")) {
                JsonArray radStrokes = json.getAsJsonArray("radStrokes");
                for (JsonElement radElem : radStrokes) {
                    if (radElem.getAsInt() == i) {
                        isInRadical = true;
                        break;
                    }
                }
            }
            
            strokes.add(new Stroke(path, points, i, isInRadical));
        }
        
        return new Character(symbol, strokes);
    }

    public static Character loadFromFile(String symbol, String filePath) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
        }
        return parseFromJson(symbol, content.toString());
    }

    public static String getDefaultCharacterPath(String character) {
        return "data/" + character + ".json";
    }

    public static Character loadDefault(String character) throws IOException {
        return loadFromFile(character, getDefaultCharacterPath(character));
    }
}
