package com.zebra.demo.rfidreader.common;

import java.nio.charset.StandardCharsets;

public class asciitohex {

    /** Convert ASCII/HEX -> HEX (no padding). */
    public static String convert(String input) {
        if (input == null || input.isEmpty()) return input;

        String s = stripWrappingQuotes(input);

        // Already HEX? normalize & return
        if (looksHexStrict(s)) {
            return s.replaceAll("\\s+", "").toUpperCase();
        }

        // Pure digits? ASCII -> HEX
        if (s.matches("^\\d+$")) {
            return asciiToHex(s);
        }

        // Other printable ASCII? -> HEX
        if (isPrintableAscii(s)) {
            return asciiToHex(s);
        }

        // Otherwise leave as-is
        return input;
    }

    /** Convert for write (byte + 16-bit word align). */
    public static String convertForWrite(String input) {
        String hex = convert(input);
        if (!looksHexLoose(hex)) return input;
        return padForWrite(hex);
    }

    /** NEW: Convert and force EXACTLY 128 bits (32 hex chars) for EPC-128. */
    public static String convertForEpc128(String input) {
        String hex = convert(input);
        if (!looksHexLoose(hex)) return input;

        String h = hex.replaceAll("\\s+","").toUpperCase();

        // byte align (even nibble count)
        if ((h.length() & 1) == 1) h = h + "0";

        // Force exactly 32 hex chars:
        if (h.length() < 32) {
            StringBuilder sb = new StringBuilder(32);
            sb.append(h);
            while (sb.length() < 32) sb.append('0'); // right-pad zeros
            h = sb.toString();
        } else if (h.length() > 32) {
            // Keep FIRST 32 (or throw if you prefer strictness)
            h = h.substring(0, 32);
            // If you'd rather fail, replace with:
            // throw new IllegalArgumentException("Payload exceeds 128 bits");
        }
        return h;
    }

    /** Pad HEX for generic word-based writes (even nibble count, then multiple of 4). */
    public static String padForWrite(String hex) {
        if (hex == null) return null;
        String h = hex.replaceAll("\\s+", "").toUpperCase();
        if (h.isEmpty()) return h;

        if ((h.length() & 1) == 1) h = h + "0"; // byte align
        int rem = h.length() & 3;               // word align (4 nibbles)
        if (rem != 0) {
            int toAdd = 4 - rem;
            StringBuilder sb = new StringBuilder(h.length() + toAdd);
            sb.append(h);
            for (int i = 0; i < toAdd; i++) sb.append('0');
            h = sb.toString();
        }
        return h;
    }

    /* ---------------- helpers ---------------- */

    private static boolean looksHexStrict(String s) {
        if (s == null) return false;
        String t = s.replaceAll("\\s+", "");
        return (t.length() % 2 == 0) && t.matches("^[0-9A-Fa-f]+$");
    }

    private static boolean looksHexLoose(String s) {
        if (s == null) return false;
        String t = s.replaceAll("\\s+", "");
        return !t.isEmpty() && t.matches("^[0-9A-Fa-f]+$");
    }

    private static boolean isPrintableAscii(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch < 0x20 || ch > 0x7E) return false;
        }
        return true;
    }

    private static String asciiToHex(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.US_ASCII);
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            int c = b & 0xFF;
            sb.append(HEX[(c >>> 4) & 0xF]).append(HEX[c & 0xF]);
        }
        return sb.toString().toUpperCase();
    }

    private static String stripWrappingQuotes(String s) {
        String t = s.trim();
        if (t.length() >= 2) {
            char f = t.charAt(0), l = t.charAt(t.length() - 1);
            if ((f == '\'' && l == '\'') ||
                    (f == '"'  && l == '"')  ||
                    (f == '\u2018' && l == '\u2019') ||
                    (f == '\u201C' && l == '\u201D')) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();
}
