package de.bedwarstab;

import java.util.Locale;

/** Bed-Wars-Werte eines Spielers. */
public record Stats(int level, double fkdr) {
    private static final int[] PRESTIGE = {0xAAAAAA, 0xFFFFFF, 0xFFAA00, 0x55FFFF, 0x00AA00, 0x00AAAA, 0xAA0000, 0xFF55FF, 0x5555FF, 0xAA00AA};
    private static final int[] RAINBOW = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0xFF55FF};

    static Stats of(int level, int finalKills, int finalDeaths) {
        return new Stats(level, (double) finalKills / Math.max(1, finalDeaths));
    }

    /** Farbe des Zeichens an Stelle index von "[123*]". Ab 1000 Sternen ist jedes Zeichen anders gefaerbt. */
    int levelColor(int index) { return level < 1000 ? PRESTIGE[level / 100] : RAINBOW[index % RAINBOW.length]; }

    String fkdrText() { return String.format(Locale.ROOT, fkdr < 100 ? "%.1f" : "%.0f", fkdr); }

    int fkdrColor() {
        double shown = Math.round(fkdr * 10) / 10.0;
        return shown >= 10 ? 0xFF5555 : shown >= 5 ? 0xFFAA00 : shown >= 3 ? 0xFFFF55 : shown >= 1 ? 0x55FF55 : 0xAAAAAA;
    }
}
