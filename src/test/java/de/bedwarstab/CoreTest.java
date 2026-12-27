package de.bedwarstab;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class CoreTest {
    static int checks;

    static void check(Object actual, Object expected) {
        checks++;
        if (!java.util.Objects.equals(actual, expected)) throw new AssertionError("erwartet " + expected + ", war " + actual);
    }

    static final List<String> SIDEBAR = List.of("\u00a7e\u00a7lBED WARS", "\u00a7712/27/26  \u00a78m57\ud83d\udc7eAC", "\u00a71", "\u00a7fDiamond II\ud83c\udf82 in \u00a7a5:45", "\u00a72",
            "\u00a7cR \u00a7fRed\ud83c\udf89: \u00a7a\u00a7l\u2713\u00a77 YOU", "\u00a79B \u00a7fBlue: \u00a7a\u00a7l\u2713", "\u00a7aG \u00a7fGreen: \u00a7a1",
            "\u00a7eY \u00a7fYellow: \u00a7c\u2717", "\u00a73", "\u00a7ewww.hypixel\ud83c\udf81.net");

    static Roster.Entry entry(int id, String name, String formatted) { return new Roster.Entry(new UUID(0x4000L, id), name, formatted, 40); }

    public static void main(String[] args) {
        Sidebar s = Sidebar.parse(SIDEBAR);
        check(s.phase(), "Diamond II");
        check(s.seconds(), 345);
        check(s.teams().size(), 4);
        check(s.ownTeam(), Team.RED);
        check(s.teams().get(Team.GREEN), new Sidebar.TeamState(false, 1, false));
        check(s.teams().get(Team.YELLOW).eliminated(), true);
        check(s.teams().get(Team.BLUE).eliminated(), false);
        check(Sidebar.parse(List.of("BED WARS", "Map: Lighthouse", "Players: 8/16", "Starting in 0:10")).inGame(), false);
        check(Sidebar.parse(List.of("SKYWARS", "R Red: \u2713", "B Blue: \u2713")).inGame(), false);
        check(Sidebar.parse(List.of()).inGame(), false);

        List<Phase.Upcoming> next = Phase.upcoming("Diamond II", 345, 4);
        check(next.stream().map(p -> p.label() + " " + Phase.time(p.seconds())).toList(),
                List.of("Diamond II 5:45", "Emerald II 11:45", "Diamond III 17:45", "Emerald III 23:45"));
        check(Phase.upcoming("Game End", 60, 4).size(), 1);
        check(Phase.upcoming("Neues Ereignis", 60, 4).get(0).label(), "Neues Ereignis");
        check(Phase.upcoming("Diamond II", 500, 1).get(0).progress(), 0f);

        Set<Team> four = Set.of(Team.RED, Team.BLUE, Team.GREEN, Team.YELLOW);
        check(Roster.teamOf(entry(1, "Test_Name1", "\u00a7c\u00a7lR \u00a7r\u00a7cTest_Name1"), four), Team.RED);
        check(Roster.teamOf(entry(1, "Test_Name1", "\u00a79[B] Test_Name1"), four), Team.BLUE);
        check(Roster.teamOf(entry(1, "Test_Name1", "\u00a7aTest_Name1"), four), Team.GREEN);
        check(Roster.teamOf(entry(1, "Test_Name1", "\u00a77Test_Name1"), four), null);
        check(Roster.teamOf(entry(1, "Test_Name1", "\u00a7dP \u00a7dTest_Name1"), four), null);
        check(Roster.teamOf(entry(1, "Test_Name1", "Test_Name1"), four), null);

        Roster roster = new Roster();
        roster.update(List.of(entry(1, "PlayerOne", "\u00a7cR \u00a7cPlayerOne"), entry(2, "PlayerTwo", "\u00a79B \u00a79PlayerTwo")), four);
        roster.onChat("PlayerTwo: PlayerOne FINAL KILL!");
        roster.onChat("\u00a79PlayerOne \u00a77was killed by \u00a7cPlayerTwo\u00a77. \u00a7b\u00a7lFINAL KILL!");
        roster.update(List.of(entry(1, "PlayerOne", "\u00a77PlayerOne")), four);
        check(roster.of(Team.RED).get(0).finalKilled, true);
        check(roster.of(Team.BLUE).get(0).finalKilled, false);
        check(roster.of(Team.BLUE).get(0).online, false);

        check(Span.lines("\u00a7bDu \u00a7lspielst\n\n\u00a7r \n\u00a7aStore"),
                List.of(List.of(new Span("Du ", 0x55FFFF), new Span("spielst", 0x55FFFF)).size() == 2
                        ? List.of(new Span("Du spielst", 0x55FFFF)) : List.of(), List.of(new Span("Store", 0x55FF55))));

        Stats stats = StatsParser.parse("{\"success\":true,\"player\":{\"achievements\":{\"bedwars_level\":309},\"stats\":{\"Bedwars\":{\"final_kills_bedwars\":800,\"final_deaths_bedwars\":1000}}}}");
        check(stats, new Stats(309, 0.8));
        check(stats.fkdrText(), "0.8");
        check(StatsParser.parse("{\"success\":true,\"player\":null}"), null);
        check(StatsParser.parse("{\"success\":true,\"player\":{}}"), new Stats(0, 0));
        check(Stats.of(1, 5, 0).fkdr(), 5.0);
        System.out.println(checks + " Pruefungen bestanden");
    }
}
