package de.bedwarstab;

import java.util.ArrayList;
import java.util.List;

/** Ablauf einer Runde. Die Zeiten sind Sekunden seit Rundenstart. */
public enum Phase {
    DIAMOND_II("Diamond II", 360, 0x55FFFF), EMERALD_II("Emerald II", 720, 0x55FF55),
    DIAMOND_III("Diamond III", 1080, 0x55FFFF), EMERALD_III("Emerald III", 1440, 0x55FF55),
    BED_GONE("Bed gone", 1800, 0xFF5555), SUDDEN_DEATH("Sudden Death", 2400, 0xAA0000),
    GAME_END("Game End", 3000, 0xFFAA00);

    public final String label;
    public final int at;
    public final int rgb;

    Phase(String label, int at, int rgb) {
        this.label = label;
        this.at = at;
        this.rgb = rgb;
    }

    public record Upcoming(String label, int seconds, int rgb, float progress) { }

    static Phase byLabel(String label) {
        String wanted = label.replace(" ", "");
        for (Phase phase : values()) if (phase.label.replace(" ", "").equalsIgnoreCase(wanted)) return phase;
        return null;
    }

    private int duration() { return ordinal() == 0 ? at : at - values()[ordinal() - 1].at; }

    /** Die naechste Phase laut Sidebar und die folgenden, aus dem bekannten Ablauf hochgerechnet. */
    static List<Upcoming> upcoming(String label, int seconds, int count) {
        List<Upcoming> result = new ArrayList<>();
        Phase next = byLabel(label);
        if (next == null) {
            result.add(new Upcoming(label, seconds, 0xFFFFFF, -1));
            return result;
        }
        result.add(new Upcoming(next.label, seconds, next.rgb, Math.clamp(1f - (float) seconds / next.duration(), 0f, 1f)));
        for (int i = next.ordinal() + 1; i < values().length && result.size() < count; i++) {
            Phase later = values()[i];
            result.add(new Upcoming(later.label, seconds + later.at - next.at, later.rgb, -1));
        }
        return result;
    }

    static String time(int seconds) { return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60; }
}
