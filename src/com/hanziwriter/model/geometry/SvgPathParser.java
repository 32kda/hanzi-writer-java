package com.hanziwriter.model.geometry;

import java.util.ArrayList;
import java.util.List;

public class SvgPathParser {

    private enum TokenType { COMMAND, NUMBER }

    private static class Token {
        final TokenType type;
        final String value;

        Token(TokenType type, String value) {
            this.type = type;
            this.value = value;
        }
    }

    public static List<PathSegment> parse(String pathData) {
        if (pathData == null || pathData.trim().isEmpty()) {
            return new ArrayList<>();
        }

        List<Token> tokens = tokenize(pathData);
        List<PathSegment> segments = new ArrayList<>();

        double cx = 0, cy = 0;
        double prevCx = 0, prevCy = 0;
        double moveToX = 0, moveToY = 0;
        char currentCmd = ' ';
        int pos = 0;

        while (pos < tokens.size()) {
            Token token = tokens.get(pos);
            char cmd;

            if (token.type == TokenType.COMMAND) {
                cmd = token.value.charAt(0);
                pos++;
                currentCmd = cmd;
            } else if (currentCmd != ' ') {
                cmd = currentCmd;
            } else {
                break;
            }

            switch (cmd) {
                case 'M': {
                    double x = readArg(tokens, pos);
                    double y = readArg(tokens, pos + 1);
                    pos += 2;
                    segments.add(new MoveTo(x, y));
                    cx = x;
                    cy = y;
                    moveToX = cx;
                    moveToY = cy;
                    prevCx = cx;
                    prevCy = cy;
                    currentCmd = 'L';
                    break;
                }
                case 'm': {
                    double dx = readArg(tokens, pos);
                    double dy = readArg(tokens, pos + 1);
                    pos += 2;
                    double x = cx + dx;
                    double y = cy + dy;
                    segments.add(new MoveTo(x, y));
                    cx = x;
                    cy = y;
                    moveToX = cx;
                    moveToY = cy;
                    prevCx = cx;
                    prevCy = cy;
                    currentCmd = 'l';
                    break;
                }
                case 'L': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double x = readArg(tokens, pos);
                        double y = readArg(tokens, pos + 1);
                        pos += 2;
                        segments.add(new LineTo(x, y));
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'l': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double dx = readArg(tokens, pos);
                        double dy = readArg(tokens, pos + 1);
                        pos += 2;
                        double x = cx + dx;
                        double y = cy + dy;
                        segments.add(new LineTo(x, y));
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'H': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double x = readArg(tokens, pos);
                        pos++;
                        segments.add(new HorizontalLineTo(x));
                        cx = x;
                    }
                    break;
                }
                case 'h': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double dx = readArg(tokens, pos);
                        pos++;
                        double x = cx + dx;
                        segments.add(new HorizontalLineTo(x));
                        cx = x;
                    }
                    break;
                }
                case 'V': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double y = readArg(tokens, pos);
                        pos++;
                        segments.add(new VerticalLineTo(y));
                        cy = y;
                    }
                    break;
                }
                case 'v': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double dy = readArg(tokens, pos);
                        pos++;
                        double y = cy + dy;
                        segments.add(new VerticalLineTo(y));
                        cy = y;
                    }
                    break;
                }
                case 'C': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double cx1 = readArg(tokens, pos);
                        double cy1 = readArg(tokens, pos + 1);
                        double cx2 = readArg(tokens, pos + 2);
                        double cy2 = readArg(tokens, pos + 3);
                        double x = readArg(tokens, pos + 4);
                        double y = readArg(tokens, pos + 5);
                        pos += 6;
                        segments.add(new CubicCurve(cx1, cy1, cx2, cy2, x, y));
                        prevCx = cx2;
                        prevCy = cy2;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'c': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double cx1 = cx + readArg(tokens, pos);
                        double cy1 = cy + readArg(tokens, pos + 1);
                        double cx2 = cx + readArg(tokens, pos + 2);
                        double cy2 = cy + readArg(tokens, pos + 3);
                        double x = cx + readArg(tokens, pos + 4);
                        double y = cy + readArg(tokens, pos + 5);
                        pos += 6;
                        segments.add(new CubicCurve(cx1, cy1, cx2, cy2, x, y));
                        prevCx = cx2;
                        prevCy = cy2;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'S': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double cx1 = cx + (cx - prevCx);
                        double cy1 = cy + (cy - prevCy);
                        double cx2 = readArg(tokens, pos);
                        double cy2 = readArg(tokens, pos + 1);
                        double x = readArg(tokens, pos + 2);
                        double y = readArg(tokens, pos + 3);
                        pos += 4;
                        segments.add(new CubicCurve(cx1, cy1, cx2, cy2, x, y));
                        prevCx = cx2;
                        prevCy = cy2;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 's': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double cx1 = cx + (cx - prevCx);
                        double cy1 = cy + (cy - prevCy);
                        double cx2 = cx + readArg(tokens, pos);
                        double cy2 = cy + readArg(tokens, pos + 1);
                        double x = cx + readArg(tokens, pos + 2);
                        double y = cy + readArg(tokens, pos + 3);
                        pos += 4;
                        segments.add(new CubicCurve(cx1, cy1, cx2, cy2, x, y));
                        prevCx = cx2;
                        prevCy = cy2;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'Q': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double qcx = readArg(tokens, pos);
                        double qcy = readArg(tokens, pos + 1);
                        double x = readArg(tokens, pos + 2);
                        double y = readArg(tokens, pos + 3);
                        pos += 4;
                        segments.add(new QuadraticCurve(qcx, qcy, x, y));
                        prevCx = qcx;
                        prevCy = qcy;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'q': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double qcx = cx + readArg(tokens, pos);
                        double qcy = cy + readArg(tokens, pos + 1);
                        double x = cx + readArg(tokens, pos + 2);
                        double y = cy + readArg(tokens, pos + 3);
                        pos += 4;
                        segments.add(new QuadraticCurve(qcx, qcy, x, y));
                        prevCx = qcx;
                        prevCy = qcy;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'T': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double qcx = cx + (cx - prevCx);
                        double qcy = cy + (cy - prevCy);
                        double x = readArg(tokens, pos);
                        double y = readArg(tokens, pos + 1);
                        pos += 2;
                        segments.add(new QuadraticCurve(qcx, qcy, x, y));
                        prevCx = qcx;
                        prevCy = qcy;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 't': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double qcx = cx + (cx - prevCx);
                        double qcy = cy + (cy - prevCy);
                        double x = cx + readArg(tokens, pos);
                        double y = cy + readArg(tokens, pos + 1);
                        pos += 2;
                        segments.add(new QuadraticCurve(qcx, qcy, x, y));
                        prevCx = qcx;
                        prevCy = qcy;
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'A': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double rx = readArg(tokens, pos);
                        double ry = readArg(tokens, pos + 1);
                        double xAxisRot = readArg(tokens, pos + 2);
                        boolean largeArc = readArg(tokens, pos + 3) != 0;
                        boolean sweep = readArg(tokens, pos + 4) != 0;
                        double x = readArg(tokens, pos + 5);
                        double y = readArg(tokens, pos + 6);
                        pos += 7;
                        segments.add(new Arc(rx, ry, xAxisRot, largeArc, sweep, x, y));
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'a': {
                    while (pos < tokens.size() && tokens.get(pos).type == TokenType.NUMBER) {
                        double rx = readArg(tokens, pos);
                        double ry = readArg(tokens, pos + 1);
                        double xAxisRot = readArg(tokens, pos + 2);
                        boolean largeArc = readArg(tokens, pos + 3) != 0;
                        boolean sweep = readArg(tokens, pos + 4) != 0;
                        double x = cx + readArg(tokens, pos + 5);
                        double y = cy + readArg(tokens, pos + 6);
                        pos += 7;
                        segments.add(new Arc(rx, ry, xAxisRot, largeArc, sweep, x, y));
                        cx = x;
                        cy = y;
                    }
                    break;
                }
                case 'Z': case 'z': {
                    segments.add(new ClosePath(cmd == 'z'));
                    cx = moveToX;
                    cy = moveToY;
                    break;
                }
            }
        }

        return segments;
    }

    private static List<Token> tokenize(String pathData) {
        List<Token> tokens = new ArrayList<>();
        StringBuilder numBuf = new StringBuilder();
        int i = 0;
        while (i < pathData.length()) {
            char c = pathData.charAt(i);

            if (isCommand(c)) {
                flushNumber(tokens, numBuf);
                tokens.add(new Token(TokenType.COMMAND, String.valueOf(c)));
                i++;
            } else if (isNumberChar(c)) {
                if (c == '-' && numBuf.length() > 0) {
                    flushNumber(tokens, numBuf);
                }
                numBuf.append(c);
                i++;
            } else {
                flushNumber(tokens, numBuf);
                i++;
            }
        }
        flushNumber(tokens, numBuf);
        return tokens;
    }

    private static void flushNumber(List<Token> tokens, StringBuilder buf) {
        if (buf.length() > 0) {
            tokens.add(new Token(TokenType.NUMBER, buf.toString()));
            buf.setLength(0);
        }
    }

    private static boolean isCommand(char c) {
        return "MmLlHhVvCcSsQqTtAaZz".indexOf(c) >= 0;
    }

    private static boolean isNumberChar(char c) {
        return Character.isDigit(c) || c == '.' || c == '-' || c == 'e' || c == 'E';
    }

    private static double readArg(List<Token> tokens, int index) {
        if (index >= 0 && index < tokens.size() && tokens.get(index).type == TokenType.NUMBER) {
            return Double.parseDouble(tokens.get(index).value);
        }
        return 0;
    }
}
