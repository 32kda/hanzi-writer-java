package com.hanziwriter.ui;

import com.hanziwriter.io.CharacterParser;
import com.hanziwriter.io.CharacterSetManager;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.quiz.CharacterSet;
import com.hanziwriter.model.quiz.QuizCard;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.*;
import java.util.List;

public class HanziWriterFrame extends JFrame {
    private HanziWriterPanel panel;
    private JTextField characterInput;
    private JButton loadButton;
    private JButton showButton;
    private JButton hideButton;
    private JButton animateButton;
    private JButton quizButton;
    private JComboBox<String> setCombo;

    private JLabel statusLabel;

    private Character currentCharacter;
    private List<String> availableSets = new ArrayList<>();
    private JButton hintButton;
    private JLabel quizInfoLabel;
    private List<QuizCard> quizCards;
    private Set<Integer> hintsUsed = new HashSet<>();
    private int currentQuizIndex = -1;

    private static final int QUIZ_CHAR_COUNT = 10;
    private static final Random RNG = new Random();

    public HanziWriterFrame() {
        setTitle("Hanzi Writer Java");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        initComponents();
        pack();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel controlPanel = new JPanel(new FlowLayout());

        characterInput = new JTextField(5);
        characterInput.setText("一");

        loadButton = new JButton("Load");
        showButton = new JButton("Show");
        hideButton = new JButton("Hide");
        animateButton = new JButton("Animate");
        quizButton = new JButton("Quiz");
        hintButton = new JButton("Show Hint");
        hintButton.setEnabled(false);

        availableSets = CharacterSetManager.listAvailableSets();
        setCombo = new JComboBox<>();
        for (String s : availableSets) {
            setCombo.addItem(s);
        }
        if (setCombo.getItemCount() == 0) {
            setCombo.addItem("(none)");
        }

        controlPanel.add(new JLabel("Char:"));
        controlPanel.add(characterInput);
        controlPanel.add(loadButton);
        controlPanel.add(showButton);
        controlPanel.add(hideButton);
        controlPanel.add(animateButton);
        controlPanel.add(new JLabel("Set:"));
        controlPanel.add(setCombo);
        controlPanel.add(quizButton);
        controlPanel.add(hintButton);

        panel = new HanziWriterPanel();
        panel.setPanelSize(400, 400);

        statusLabel = new JLabel(" ");
        statusLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 12));
        panel.setStatusConsumer(msg -> SwingUtilities.invokeLater(() -> statusLabel.setText(msg)));

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(controlPanel, BorderLayout.NORTH);

        quizInfoLabel = new JLabel(" ", SwingConstants.CENTER);
        quizInfoLabel.setVisible(false);
        northPanel.add(quizInfoLabel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        loadButton.addActionListener(e -> loadCharacter());
        showButton.addActionListener(e -> panel.showCharacter(500));
        hideButton.addActionListener(e -> panel.hideCharacter(500));
        animateButton.addActionListener(e -> panel.animateCharacter());
        quizButton.addActionListener(e -> startQuizSession());

        hintButton.addActionListener(e -> {
            if (panel.isQuizActive() && currentQuizIndex >= 0) {
                panel.setOutlineVisible(true);
                hintsUsed.add(currentQuizIndex);
            }
        });

        panel.setOnQuizCharacterChanged(index -> {
            currentQuizIndex = index;
            if (quizCards != null && index < quizCards.size()) {
                QuizCard card = quizCards.get(index);
                String text = card.getPinyin();
                String trans = card.getTranslation();
                if (!trans.isEmpty()) {
                    if (trans.length() > 40) trans = trans.substring(0, 40) + "...";
                    text += " \u2014 " + trans;
                }
                quizInfoLabel.setText(text);
                quizInfoLabel.setVisible(true);
            }
            hintButton.setEnabled(quizCards != null);
        });

        characterInput.addActionListener(e -> loadCharacter());

        loadCharacter();
    }

    private void loadCharacter() {
        String charStr = characterInput.getText();
        if (charStr == null || charStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a character");
            return;
        }
        try {
            Character character = CharacterSetManager.loadCharacterData(charStr);
            statusLabel.setText(" ");
            panel.loadCharacter(character);
            currentCharacter = character;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void startQuizSession() {
        String selected = (String) setCombo.getSelectedItem();
        if (selected == null || selected.equals("(none)") || availableSets.isEmpty()) {
            panel.startSingleCharQuiz();
            return;
        }
        try {
            File csvFile = new File("data/sets/" + selected + "/characters.csv");
            if (csvFile.isFile()) {
                startCsvQuizSession(selected);
            } else {
                startJsonQuizSession(selected);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error starting quiz: " + ex.getMessage());
        }
    }

    private void startJsonQuizSession(String selected) throws Exception {
        CharacterSet set = CharacterSetManager.loadSet(selected);
        List<Character> chars = CharacterSetManager.pickRandom(set, QUIZ_CHAR_COUNT, RNG);
        if (chars.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No characters could be loaded from set");
            return;
        }
        StringBuilder sb = new StringBuilder("Quiz characters: ");
        for (Character c : chars) sb.append(c.getSymbol()).append(" ");
        System.out.println(sb.toString());

        quizInfoLabel.setVisible(false);
        hintButton.setEnabled(false);
        quizCards = null;
        hintsUsed.clear();

        panel.startQuizSession(chars, results ->
            SwingUtilities.invokeLater(() -> showQuizResults(results, 0, 0)));
    }

    private void startCsvQuizSession(String selected) throws Exception {
        List<QuizCard> allCards = CharacterSetManager.loadCsvSet(selected);
        List<QuizCard> cards = new ArrayList<>(allCards);
        Collections.shuffle(cards, RNG);
        int count = Math.min(QUIZ_CHAR_COUNT, cards.size());
        cards = cards.subList(0, count);

        List<String> symbols = new ArrayList<>();
        for (QuizCard card : cards) symbols.add(card.getCharacter());
        List<Character> chars = CharacterSetManager.loadCharacters(symbols);
        if (chars.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No characters could be loaded from set");
            return;
        }

        StringBuilder sb = new StringBuilder("Quiz characters: ");
        for (Character c : chars) sb.append(c.getSymbol()).append(" ");
        System.out.println(sb.toString());

        quizCards = cards;
        hintsUsed.clear();
        currentQuizIndex = -1;
        hintButton.setEnabled(true);

        panel.startQuizSession(chars, results ->
            SwingUtilities.invokeLater(() -> {
                showQuizResults(results, hintsUsed.size(), quizCards.size());
                quizCards = null;
                hintsUsed.clear();
                hintButton.setEnabled(false);
                quizInfoLabel.setVisible(false);
            }));
    }

    private void showQuizResults(List<HanziWriterPanel.CharQuizResult> results, int hintsUsed, int totalCards) {
        StringBuilder html = new StringBuilder("<html>Quiz Results:<br>");
        for (HanziWriterPanel.CharQuizResult r : results) {
            html.append(r.character)
                .append(", correct strokes ")
                .append(r.correctStrokes)
                .append("/")
                .append(r.totalStrokes)
                .append("<br>");
        }
        if (totalCards > 0) {
            html.append("<br>hints used: ").append(hintsUsed)
                .append("/").append(totalCards);
        }
        html.append("</html>");
        JOptionPane.showMessageDialog(this, html.toString(),
            "Quiz Complete", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new HanziWriterFrame().setVisible(true);
        });
    }
}
