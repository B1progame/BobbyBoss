package me.geyserextensionists.geyserdisplayentity.util;

/**
 * Pads the lines of a text so Bedrock's always-centered primitive text looks left or right aligned.
 * ponytail: widths come from the default font table, so custom font glyphs measure as 6 px (±1-2 px off).
 */
public final class TextAlign {

    public static final int CENTER = 0, LEFT = 1, RIGHT = 2;

    private TextAlign() {
    }

    public static String align(String text, int alignment) {
        if (alignment == CENTER || text.indexOf('\n') < 0) return text;
        String[] lines = text.split("\n", -1);
        int[] widths = new int[lines.length];
        int max = 0;
        for (int i = 0; i < lines.length; i++) {
            widths[i] = width(lines[i]);
            max = Math.max(max, widths[i]);
        }
        StringBuilder out = new StringBuilder(text.length() + 32);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            int spaces = Math.round((max - widths[i]) / 4f); // a space is 4 px
            if (alignment == RIGHT) {
                out.append(" ".repeat(spaces)).append(lines[i]);
            } else {
                out.append(lines[i]);
                // Bedrock trims trailing spaces; a no-break space after them keeps them. It is as wide as a space,
                // so it counts as the last one (one space too many pushed the longest line right in game).
                if (spaces > 0) out.append(" ".repeat(spaces - 1)).append(' ');
            }
        }
        return out.toString();
    }

    /** Width in font pixels of one line with legacy § codes, as Bedrock's default font draws it. */
    public static int width(String line) {
        int total = 0;
        boolean bold = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '§' && i + 1 < line.length()) {
                char code = Character.toLowerCase(line.charAt(++i));
                if (code == 'l') bold = true;
                else if (code == 'r') bold = false;
                continue;
            }
            total += charWidth(c) + (bold && c != ' ' ? 1 : 0);
        }
        return total;
    }

    // Advance (glyph + 1 px gap) of the default Minecraft font
    private static int charWidth(char c) {
        return switch (c) {
            case '!', ',', ':', ';', '|', 'i', '¡' -> 2;
            case '.', '\'', '`', 'l', '·' -> 3;
            case ' ', 'I', '[', ']', 't', '•', '°' -> 4;
            case '"', '(', ')', '*', '<', '>', 'f', 'k', '{', '}' -> 5;
            case '@', '~', '®' -> 7;
            default -> 6;
        };
    }
}
