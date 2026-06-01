package com.hanziwriter.ui;

import com.hanziwriter.io.CharacterParser;
import com.hanziwriter.io.CharacterSetManager;
import com.hanziwriter.model.character.Character;
import com.hanziwriter.model.quiz.CharacterSet;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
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

        panel = new HanziWriterPanel();
        panel.setPanelSize(400, 400);

        statusLabel = new JLabel(" ");
        statusLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 12));
        panel.setStatusConsumer(msg -> SwingUtilities.invokeLater(() -> statusLabel.setText(msg)));

        add(controlPanel, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        loadButton.addActionListener(e -> loadCharacter());
        showButton.addActionListener(e -> panel.showCharacter(500));
        hideButton.addActionListener(e -> panel.hideCharacter(500));
        animateButton.addActionListener(e -> panel.animateCharacter());
        quizButton.addActionListener(e -> startQuizSession());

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
            CharacterSet set = CharacterSetManager.loadSet(selected);
            List<Character> chars = CharacterSetManager.pickRandom(set, QUIZ_CHAR_COUNT, RNG);
            if (chars.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No characters could be loaded from set");
                return;
            }
            StringBuilder sb = new StringBuilder("Quiz characters: ");
            for (Character c : chars) sb.append(c.getSymbol()).append(" ");
            System.out.println(sb.toString());

            panel.startQuizSession(chars, results ->
                SwingUtilities.invokeLater(() -> {
                    StringBuilder html = new StringBuilder("<html>Quiz Results:<br>");
                    for (HanziWriterPanel.CharQuizResult r : results) {
                        html.append(r.character)
                            .append(", correct strokes ")
                            .append(r.correctStrokes)
                            .append("/")
                            .append(r.totalStrokes)
                            .append("<br>");
                    }
                    html.append("</html>");
                    JOptionPane.showMessageDialog(this, html.toString(),
                        "Quiz Complete", JOptionPane.INFORMATION_MESSAGE);
                }));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error starting quiz: " + ex.getMessage());
        }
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
