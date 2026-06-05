package com.hanziwriter.io;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hanziwriter.model.quiz.CharacterSet;
import com.hanziwriter.model.quiz.QuizCard;

import com.hanziwriter.model.character.Character;

import java.io.*;
import java.util.*;

public class CharacterSetManager {

    private static final String SETS_DIR = "data/sets";

    public static List<String> listAvailableSets() {
        File dir = new File(SETS_DIR);
        if (!dir.isDirectory()) return Collections.emptyList();

        File[] subdirs = dir.listFiles(File::isDirectory);
        if (subdirs == null) return Collections.emptyList();

        List<String> names = new ArrayList<>();
        for (File sub : subdirs) {
            if (new File(sub, "characters.json").isFile() || new File(sub, "characters.csv").isFile()) {
                names.add(sub.getName());
            }
        }
        Collections.sort(names);
        return names;
    }

    public static CharacterSet loadSet(String setName) throws IOException {
        File jsonFile = new File(SETS_DIR + "/" + setName + "/characters.json");
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(jsonFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
        }

        Gson gson = new Gson();
        JsonObject obj = gson.fromJson(content.toString(), JsonObject.class);
        JsonArray arr = obj.getAsJsonArray("characters");

        List<String> chars = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            chars.add(arr.get(i).getAsString());
        }

        return new CharacterSet(setName, chars);
    }

    public static List<QuizCard> loadCsvSet(String setName) throws IOException {
        File csvFile = new File(SETS_DIR + "/" + setName + "/characters.csv");
        List<QuizCard> cards = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = parseCsvLine(line);
                String character = parts.length > 0 ? parts[0] : "";
                if (character.isEmpty()) continue;
                String pinyin = parts.length > 1 ? parts[1] : "";
                String translation = parts.length > 2 ? parts[2] : "";
                cards.add(new QuizCard(character, pinyin, translation));
            }
        }
        return cards;
    }

    private static String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    public static Character loadCharacterData(String symbol) throws IOException {
        String path = CharacterParser.getDefaultCharacterPath(symbol);
        File f = new File(path);
        if (f.isFile()) {
            return CharacterParser.loadFromFile(symbol, path);
        }
        String hexPath = "data/u" + Integer.toHexString(symbol.charAt(0)) + ".json";
        File hexFile = new File(hexPath);
        if (hexFile.isFile()) {
            return CharacterParser.loadFromFile(symbol, hexPath);
        }
        throw new FileNotFoundException("Character data not found for: " + symbol);
    }

    public static List<Character> loadCharacters(List<String> symbols) {
        List<Character> result = new ArrayList<>();
        for (String s : symbols) {
            try {
                result.add(loadCharacterData(s));
            } catch (Exception e) {
                System.err.println("Skipping " + s + ": " + e.getMessage());
            }
        }
        return result;
    }

    public static List<Character> pickRandom(CharacterSet set, int n, Random rng) {
        List<String> pool = new ArrayList<>(set.getCharacters());
        Collections.shuffle(pool, rng);
        int count = Math.min(n, pool.size());
        List<String> selected = pool.subList(0, count);
        return loadCharacters(selected);
    }
}
