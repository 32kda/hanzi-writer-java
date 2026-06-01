package com.hanziwriter.model.state;

public class Color {
    private final int r;
    private final int g;
    private final int b;
    private final double a;

    public Color(int r, int g, int b, double a) {
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
    }

    public Color(int r, int g, int b) {
        this(r, g, b, 1.0);
    }

    public int getR() {
        return r;
    }

    public int getG() {
        return g;
    }

    public int getB() {
        return b;
    }

    public double getA() {
        return a;
    }

    public static Color fromHex(String hex) {
        String clean = hex.replaceAll("[^0-9A-Fa-f]", "");
        if (clean.length() == 3) {
            clean = "" + clean.charAt(0) + clean.charAt(0) 
                  + clean.charAt(1) + clean.charAt(1) 
                  + clean.charAt(2) + clean.charAt(2);
        }
        
        int r = Integer.parseInt(clean.substring(0, 2), 16);
        int g = Integer.parseInt(clean.substring(2, 4), 16);
        int b = Integer.parseInt(clean.substring(4, 6), 16);
        
        return new Color(r, g, b, 1.0);
    }

    public static Color fromRgbString(String rgb) {
        rgb = rgb.toUpperCase().trim();
        String[] patterns = {
            "^RGBA?\\s*\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s*,\\s*([\\d.]+))?\\s*\\)$"
        };
        
        for (String pattern : patterns) {
            String cleaned = rgb.replaceAll(pattern, "$1,$2,$3,$4");
            String[] parts = cleaned.split(",");
            if (parts.length >= 3) {
                int r = Integer.parseInt(parts[0].trim());
                int g = Integer.parseInt(parts[1].trim());
                int b = Integer.parseInt(parts[2].trim());
                double a = parts.length > 3 && !parts[3].trim().isEmpty() 
                    ? Double.parseDouble(parts[3].trim()) : 1.0;
                return new Color(r, g, b, a);
            }
        }
        
        throw new IllegalArgumentException("Invalid color: " + rgb);
    }

    public static Color fromString(String colorString) {
        colorString = colorString.trim().toUpperCase();
        if (colorString.startsWith("#")) {
            return fromHex(colorString);
        } else if (colorString.startsWith("RGB")) {
            return fromRgbString(colorString);
        } else {
            throw new IllegalArgumentException("Invalid color format: " + colorString);
        }
    }

    public String toRgbaString() {
        return String.format("rgba(%d,%d,%d,%.2f)", r, g, b, a);
    }

    public java.awt.Color toAwtColor() {
        return new java.awt.Color(r, g, b, (int) (a * 255));
    }
}
