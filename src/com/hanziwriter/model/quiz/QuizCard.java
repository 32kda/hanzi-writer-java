package com.hanziwriter.model.quiz;

public class QuizCard {
    private final String character;
    private final String pinyin;
    private final String translation;

    public QuizCard(String character, String pinyin, String translation) {
        this.character = character;
        this.pinyin = pinyin;
        this.translation = translation;
    }

    public String getCharacter() {
        return character;
    }

    public String getPinyin() {
        return pinyin;
    }

    public String getTranslation() {
        return translation;
    }
}
