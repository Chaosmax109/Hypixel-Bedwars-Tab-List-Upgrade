package de.bedwarstab;

import java.util.ArrayList;
import java.util.List;

/** Einfarbiges Textstueck. */
public record Span(String text, int rgb) {
    private static final int[] CODES = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    /** Zerlegt Text mit Farbcodes in Zeilen. Leere Zeilen fallen weg. */
    static List<List<Span>> lines(String legacy) {
        List<List<Span>> result = new ArrayList<>();
        int color = 0xFFFFFF;
        for (String line : legacy.split("\n")) {
            List<Span> spans = new ArrayList<>();
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c != '\u00a7' || i + 1 == line.length()) {
                    text.append(c);
                    continue;
                }
                int code = Character.digit(line.charAt(++i), 16);
                boolean reset = line.charAt(i) == 'r' || line.charAt(i) == 'R';
                if (code < 0 && !reset) continue; // fett, kursiv usw.
                if (!text.isEmpty()) spans.add(new Span(text.toString(), color));
                text.setLength(0);
                color = reset ? 0xFFFFFF : CODES[code];
            }
            if (!text.isEmpty()) spans.add(new Span(text.toString(), color));
            if (spans.stream().anyMatch(span -> !span.text().isBlank())) result.add(spans);
        }
        return result;
    }
}
