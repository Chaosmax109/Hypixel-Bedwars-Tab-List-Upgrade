package de.bedwarstab;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Merkt sich die Spieler einer Runde, denn Ausgeschiedene verschwinden aus der Tabliste oder verlieren ihr Team. */
public class Roster {
    /** formatted ist der angezeigte Name mit Farbcodes, wie ihn die normale Tabliste zeigen wuerde. */
    public record Entry(UUID id, String name, String formatted, int ping) { }

    public static final class Player {
        public final UUID id;
        public final String name;
        public final Team team;
        public int ping;
        public boolean online, finalKilled;

        Player(UUID id, String name, Team team) {
            this.id = id;
            this.name = name;
            this.team = team;
        }
    }

    private static final Pattern LETTER = Pattern.compile("^\\[?([BGRYAWPS])\\]? ");
    private static final Pattern FINAL_KILL = Pattern.compile("^(\\w{1,16}) .*FINAL KILL!$");
    private final Map<UUID, Player> players = new LinkedHashMap<>();

    static Team teamOf(Entry entry, Collection<Team> present) {
        int at = entry.formatted().indexOf(entry.name());
        String prefix = at < 0 ? entry.formatted() : entry.formatted().substring(0, at);
        Matcher letter = LETTER.matcher(prefix.replaceAll("\u00a7.", "").stripLeading());
        Team team = letter.find() ? Team.byLetter(letter.group(1).charAt(0)) : null;
        if (team == null) {
            // Ohne Buchstabe entscheidet die letzte Farbe vor dem Namen
            Matcher colors = Pattern.compile("\u00a7([0-9a-f])").matcher(prefix);
            while (colors.find()) team = Team.byColorCode(colors.group(1).charAt(0));
        }
        return team != null && present.contains(team) ? team : null;
    }

    void update(List<Entry> entries, Collection<Team> present) {
        for (Player player : players.values()) player.online = false;
        for (Entry entry : entries) {
            Player player = players.get(entry.id());
            if (player == null) {
                Team team = teamOf(entry, present);
                if (team == null) continue;
                player = new Player(entry.id(), entry.name(), team);
                players.put(entry.id(), player);
            }
            player.online = true;
            player.ping = entry.ping();
        }
    }

    void onChat(String raw) {
        Matcher kill = FINAL_KILL.matcher(raw.replaceAll("\u00a7.", "").trim());
        if (!kill.matches()) return;
        for (Player player : players.values()) if (player.name.equals(kill.group(1))) player.finalKilled = true;
    }

    void clear() { players.clear(); }

    List<Player> of(Team team) {
        List<Player> result = new ArrayList<>();
        for (Player player : players.values()) if (player.team == team) result.add(player);
        return result;
    }

    Collection<Player> all() { return players.values(); }
}
