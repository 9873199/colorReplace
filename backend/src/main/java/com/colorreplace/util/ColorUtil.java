package com.colorreplace.util;

import java.awt.Color;

public class ColorUtil {

    public static double calculateDeltaE(Color c1, Color c2, String algorithm) {
        if ("RGB".equalsIgnoreCase(algorithm)) {
            return calculateRgbDistance(c1, c2);
        } else {
            return calculateCiede2000(c1, c2);
        }
    }

    public static double calculateRgbDistance(Color c1, Color c2) {
        int r1 = c1.getRed();
        int g1 = c1.getGreen();
        int b1 = c1.getBlue();
        int r2 = c2.getRed();
        int g2 = c2.getGreen();
        int b2 = c2.getBlue();

        return Math.sqrt(Math.pow(r1 - r2, 2) + Math.pow(g1 - g2, 2) + Math.pow(b1 - b2, 2));
    }

    public static double calculateCiede2000(Color c1, Color c2) {
        double[] lab1 = rgbToLab(c1.getRed(), c1.getGreen(), c1.getBlue());
        double[] lab2 = rgbToLab(c2.getRed(), c2.getGreen(), c2.getBlue());
        
        return ciede2000(lab1[0], lab1[1], lab1[2], lab2[0], lab2[1], lab2[2]);
    }

    private static double[] rgbToLab(int r, int g, int b) {
        double rn = r / 255.0;
        double gn = g / 255.0;
        double bn = b / 255.0;

        rn = rn > 0.04045 ? Math.pow((rn + 0.055) / 1.055, 2.4) : rn / 12.92;
        gn = gn > 0.04045 ? Math.pow((gn + 0.055) / 1.055, 2.4) : gn / 12.92;
        bn = bn > 0.04045 ? Math.pow((bn + 0.055) / 1.055, 2.4) : bn / 12.92;

        rn *= 100;
        gn *= 100;
        bn *= 100;

        double x = rn * 0.4124 + gn * 0.3576 + bn * 0.1805;
        double y = rn * 0.2126 + gn * 0.7152 + bn * 0.0722;
        double z = rn * 0.0193 + gn * 0.1192 + bn * 0.9505;

        double xn = 95.047;
        double yn = 100.000;
        double zn = 108.883;

        x = x / xn;
        y = y / yn;
        z = z / zn;

        x = x > 0.008856 ? Math.pow(x, 1.0 / 3.0) : (7.787 * x) + (16.0 / 116.0);
        y = y > 0.008856 ? Math.pow(y, 1.0 / 3.0) : (7.787 * y) + (16.0 / 116.0);
        z = z > 0.008856 ? Math.pow(z, 1.0 / 3.0) : (7.787 * z) + (16.0 / 116.0);

        double l = (116 * y) - 16;
        double a = 500 * (x - y);
        double bLab = 200 * (y - z);

        return new double[]{l, a, bLab};
    }

    private static double ciede2000(double l1, double a1, double b1, double l2, double a2, double b2) {
        double c1 = Math.sqrt(a1 * a1 + b1 * b1);
        double c2 = Math.sqrt(a2 * a2 + b2 * b2);
        double cBar = (c1 + c2) / 2.0;
        double cBar7 = Math.pow(cBar, 7);
        double g = 0.5 * (1 - Math.sqrt(cBar7 / (cBar7 + Math.pow(25, 7))));

        double a1Prime = a1 * (1 + g);
        double a2Prime = a2 * (1 + g);
        double c1Prime = Math.sqrt(a1Prime * a1Prime + b1 * b1);
        double c2Prime = Math.sqrt(a2Prime * a2Prime + b2 * b2);

        double h1Prime = calculateHPrime(a1Prime, b1);
        double h2Prime = calculateHPrime(a2Prime, b2);

        double deltaLPrime = l2 - l1;
        double deltaCPrime = c2Prime - c1Prime;
        double deltaHPrime = calculateDeltaHPrime(c1Prime, c2Prime, h1Prime, h2Prime);

        double lBarPrime = (l1 + l2) / 2.0;
        double cBarPrime = (c1Prime + c2Prime) / 2.0;
        double hBarPrime = calculateHBarPrime(h1Prime, h2Prime, c1Prime, c2Prime);

        double t = 1 - 0.17 * Math.cos(Math.toRadians(hBarPrime - 30))
                + 0.24 * Math.cos(Math.toRadians(2 * hBarPrime))
                + 0.32 * Math.cos(Math.toRadians(3 * hBarPrime + 6))
                - 0.20 * Math.cos(Math.toRadians(4 * hBarPrime - 63));

        double deltaTheta = 30 * Math.exp(-Math.pow((hBarPrime - 275) / 25, 2));
        double cBarPrime7 = Math.pow(cBarPrime, 7);
        double rc = 2 * Math.sqrt(cBarPrime7 / (cBarPrime7 + Math.pow(25, 7)));
        double sl = 1 + (0.015 * Math.pow(lBarPrime - 50, 2)) / Math.sqrt(20 + Math.pow(lBarPrime - 50, 2));
        double sc = 1 + 0.045 * cBarPrime;
        double sh = 1 + 0.015 * cBarPrime * t;
        double rt = -Math.sin(Math.toRadians(2 * deltaTheta)) * rc;

        return Math.sqrt(
                Math.pow(deltaLPrime / sl, 2) +
                Math.pow(deltaCPrime / sc, 2) +
                Math.pow(deltaHPrime / sh, 2) +
                rt * (deltaCPrime / sc) * (deltaHPrime / sh)
        );
    }

    private static double calculateHPrime(double a, double b) {
        if (a == 0 && b == 0) return 0;
        double h = Math.toDegrees(Math.atan2(b, a));
        return h < 0 ? h + 360 : h;
    }

    private static double calculateDeltaHPrime(double c1, double c2, double h1, double h2) {
        if (c1 == 0 || c2 == 0) return 0;
        double diff = h2 - h1;
        if (Math.abs(diff) <= 180) return diff;
        else if (diff > 180) return diff - 360;
        else return diff + 360;
    }

    private static double calculateHBarPrime(double h1, double h2, double c1, double c2) {
        if (c1 == 0 || c2 == 0) return h1 + h2;
        double diff = Math.abs(h1 - h2);
        double sum = h1 + h2;
        if (diff <= 180) return sum / 2.0;
        else if (sum < 360) return (sum + 360) / 2.0;
        else return (sum - 360) / 2.0;
    }

    public static Color hexToColor(String hex) {
        if (hex == null || hex.isEmpty()) {
            return Color.BLACK;
        }
        hex = hex.replace("#", "");
        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2);
        }
        try {
            int r = Integer.parseInt(hex.substring(0, 2), 16);
            int g = Integer.parseInt(hex.substring(2, 4), 16);
            int b = Integer.parseInt(hex.substring(4, 6), 16);
            return new Color(r, g, b);
        } catch (Exception e) {
            return Color.BLACK;
        }
    }

    public static String colorToHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    public static double toleranceToThreshold(double tolerance, String algorithm) {
        if ("RGB".equalsIgnoreCase(algorithm)) {
            return tolerance * 4.417;
        } else {
            return tolerance * 1.0;
        }
    }
}
