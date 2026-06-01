package com.hanziwriter;

import com.hanziwriter.ui.HanziWriterFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            
            HanziWriterFrame frame = new HanziWriterFrame();
            frame.setVisible(true);
        });
    }
}
