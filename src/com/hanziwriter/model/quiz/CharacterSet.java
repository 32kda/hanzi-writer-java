package com.hanziwriter.model.quiz;

import java.util.List;

public class CharacterSet {
    private final String name;
    private final List<String> characters;

    public CharacterSet(String name, List<String> characters) {
        this.name = name;
        this.characters = characters;
    }

    public String getName() {
        return name;
    }

    public List<String> getCharacters() {
        return characters;
    }

    public int size() {
        return characters.size();
    }
}
