package de.bedwarstab;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ausgewertete Hypixel-Sidebar. teams ist leer, solange keine Bed-Wars-Runde laeuft. */
public record Sidebar(String phase, int seconds, Map<Team, TeamState> teams) {
    /** alive zaehlt nur, wenn das Bett weg ist und Hypixel die verbliebenen Spieler nennt. */
    public record TeamState(boolean bed, int alive, boolean own) {
        boolean eliminated() { return !bed && alive == 0; }
    }

    private static final Pattern PHASE = Pattern.compile("^(.+?) in (\\d{1,2}):(\\d{2})$");
    private static final Pattern TEAM = Pattern.compile("^([BGRYAWPS]) ?[A-Z][a-z]+: ?([\u2713\u2714\u2717\u2718]|\\d+)( ?YOU)?$");
    static final Sidebar NONE = new Sidebar(null, 0, Map.of());

    /** Hypixel haengt unsichtbare Emojis und Farbcodes in die Zeilen, damit jede eindeutig ist. */
    static String clean(String raw) {
        return raw.replaceAll("\u00a7.", "").replaceAll("[^\\x20-\\x7E\u2713\u2714\u2717\u2718]", "").replaceAll(" +", " ").trim();
    }

    /** Erste Zeile ist der Titel. */
    static Sidebar parse(List<String> lines) {
        if (lines.isEmpty() || !clean(lines.get(0)).toUpperCase().contains("BED WARS")) return NONE;
        String phase = null;
        int seconds = 0;
        Map<Team, TeamState> teams = new EnumMap<>(Team.class);
        for (String raw : lines.subList(1, lines.size())) {
            String line = clean(raw);
            Matcher team = TEAM.matcher(line);
            if (team.matches()) {
                char state = team.group(2).charAt(0);
                boolean bed = state == '\u2713' || state == '\u2714';
                teams.put(Team.byLetter(team.group(1).charAt(0)),
                        new TeamState(bed, Character.isDigit(state) ? Integer.parseInt(team.group(2)) : 0, team.group(3) != null));
                continue;
            }
            Matcher next = PHASE.matcher(line);
            // "Starting in 0:10" gehoert zur Wartelobby
            if (next.matches() && !next.group(1).startsWith("Start")) {
                phase = next.group(1);
                seconds = Integer.parseInt(next.group(2)) * 60 + Integer.parseInt(next.group(3));
            }
        }
        return teams.size() < 2 ? NONE : new Sidebar(phase, seconds, teams);
    }

    boolean inGame() { return !teams.isEmpty(); }

    Team ownTeam() {
        for (Map.Entry<Team, TeamState> entry : teams.entrySet()) if (entry.getValue().own()) return entry.getKey();
        return null;
    }
}
