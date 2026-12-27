package de.bedwarstab;

import java.util.List;

/** Alles, was fuer ein Bild der Tabliste noetig ist. */
public record TabView(List<List<Span>> header, List<List<Span>> footer, String phaseTitle, List<Phase.Upcoming> phases, List<Panel> panels) {
    public record Panel(Team team, Sidebar.TeamState state, List<Row> rows) { }

    /** stats ist null, solange keine Werte bekannt sind. */
    public record Row(Roster.Player player, Stats stats, boolean self, boolean threat) {
        boolean out() { return player.finalKilled; }
    }
}
