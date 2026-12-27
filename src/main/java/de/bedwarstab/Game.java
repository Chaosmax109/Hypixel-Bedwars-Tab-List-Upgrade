package de.bedwarstab;

import java.util.ArrayList;
import java.util.List;
import net.labymod.api.client.Minecraft;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.serializer.legacy.LegacyComponentSerializer;
import net.labymod.api.client.network.NetworkPlayerInfo;
import net.labymod.api.client.network.server.ServerData;
import net.labymod.api.client.scoreboard.DisplaySlot;
import net.labymod.api.client.scoreboard.Scoreboard;
import net.labymod.api.client.scoreboard.ScoreboardObjective;
import net.labymod.api.client.scoreboard.ScoreboardScore;
import net.labymod.api.client.scoreboard.ScoreboardTeam;
import net.labymod.api.client.scoreboard.TabList;
import net.labymod.api.util.I18n;

/** Liest die laufende Runde aus Sidebar und Tabliste. */
public class Game {
    private static final int FOLLOWING = 4;
    private static final DisplaySlot[] HEALTH_SLOTS = {DisplaySlot.PLAYER_LIST, DisplaySlot.BELOW_NAME};
    private final BedwarsTabAddon addon;
    private final Minecraft minecraft;
    private final Roster roster = new Roster();
    private Sidebar sidebar = Sidebar.NONE;
    private boolean healthSeen;
    private int updates;

    Game(BedwarsTabAddon addon) {
        this.addon = addon;
        this.minecraft = addon.labyAPI().minecraft();
    }

    boolean running() { return sidebar.inGame(); }
    Sidebar sidebar() { return sidebar; }
    void onChat(String line) { roster.onChat(line); }

    void reset() {
        healthSeen = false;
        updates = 0;
        sidebar = Sidebar.NONE;
        roster.clear();
    }

    void update() {
        sidebar = minecraft.isIngame() && onHypixel() ? Sidebar.parse(sidebarLines()) : Sidebar.NONE;
        if (sidebar.inGame()) roster.update(entries(), sidebar.teams().keySet());
    }

    private boolean onHypixel() {
        ServerData server = addon.labyAPI().serverController().getCurrentServerData();
        return server != null && server.address().getHost().toLowerCase().contains("hypixel");
    }

    static String legacy(Component component) {
        return component == null ? "" : LegacyComponentSerializer.legacySection().serialize(component);
    }

    List<String> sidebarLines() {
        List<String> lines = new ArrayList<>();
        Scoreboard board = minecraft.getScoreboard();
        ScoreboardObjective objective = board == null ? null : board.getObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return lines;
        lines.add(legacy(objective.getTitle()));
        for (ScoreboardScore score : board.getScores(objective)) {
            ScoreboardTeam team = board.teamByEntry(score.getName());
            lines.add(team == null ? score.getName() : legacy(team.getPrefix()) + score.getName() + legacy(team.getSuffix()));
        }
        return lines;
    }

    List<Roster.Entry> entries() {
        List<Roster.Entry> entries = new ArrayList<>();
        if (minecraft.getClientPacketListener() == null) return entries;
        for (NetworkPlayerInfo info : minecraft.getClientPacketListener().getNetworkPlayerInfos()) {
            String name = info.profile().getUsername();
            if (name == null || info.profile().getUniqueId() == null) continue;
            String shown = legacy(info.displayName());
            int at = shown.indexOf(name);
            // Steht vor dem Namen nichts, kommt das Team aus dem Scoreboard
            if (at <= 0) shown = (info.getTeam() == null ? "" : legacy(info.getTeam().getPrefix())) + name;
            entries.add(new Roster.Entry(info.profile().getUniqueId(), name, shown, info.getCurrentPing()));
        }
        return entries;
    }

    /** HP, wie Hypixel sie in der Tabliste oder unter den Namen ueber den Koepfen zeigt. null, wenn es keine gibt. */
    Integer health(String name) {
        Scoreboard board = minecraft.getScoreboard();
        if (board == null) return null;
        for (DisplaySlot slot : HEALTH_SLOTS) {
            ScoreboardObjective objective = board.getObjective(slot);
            ScoreboardScore score = objective == null ? null : objective.getScore(name);
            if (score != null) return score.getValue();
        }
        return null;
    }

    /** true zu festen Zeitpunkten einer Runde, in der bisher niemand HP hat. */
    boolean healthMissing() {
        if (!running()) return false;
        healthSeen = healthSeen || roster.all().stream().anyMatch(player -> health(player.name) != null);
        updates++;
        return !healthSeen && (updates == 60 || updates == 480); // nach etwa 15 Sekunden und 2 Minuten
    }

    List<String> healthLines() {
        List<String> lines = new ArrayList<>();
        Scoreboard board = minecraft.getScoreboard();
        for (DisplaySlot slot : HEALTH_SLOTS) {
            ScoreboardObjective objective = board == null ? null : board.getObjective(slot);
            lines.add(slot + ": " + (objective == null ? "leer" : objective.getName() + " | " + legacy(objective.getTitle()) + " | " + objective.getRenderType()));
            if (objective == null) continue;
            for (ScoreboardScore score : board.getScores(objective)) lines.add("  " + score.getName() + " = " + score.getValue());
        }
        return lines;
    }

    List<Phase.Upcoming> phases(int count) {
        return sidebar.phase() == null ? List.of() : Phase.upcoming(sidebar.phase(), sidebar.seconds(), count);
    }

    TabView view() {
        BedwarsTabConfig config = addon.configuration();
        TabList list = minecraft.getTabList();
        boolean texts = config.showTexts().get() && list != null;
        Team own = sidebar.ownTeam();
        String self = minecraft.sessionAccessor().getSession().getUsername();
        List<TabView.Panel> panels = new ArrayList<>();
        for (Team team : Team.values()) {
            Sidebar.TeamState state = sidebar.teams().get(team);
            if (state == null) continue;
            List<TabView.Row> rows = new ArrayList<>();
            for (Roster.Player player : roster.of(team)) {
                Stats stats = config.showStats().get() ? addon.stats().get(player.id) : null;
                boolean threat = config.warn().get() && team != own && stats != null && stats.fkdr() >= config.warnFkdr().get();
                rows.add(new TabView.Row(player, stats, player.online && !player.finalKilled ? health(player.name) : null, player.name.equals(self), threat));
            }
            panels.add(new TabView.Panel(team, state, rows));
        }
        return new TabView(texts ? Span.lines(legacy(list.header())) : List.of(), texts ? Span.lines(legacy(list.footer())) : List.of(),
                I18n.translate("bedwarstab.nextPhase"), config.showPhases().get() ? phases(FOLLOWING) : List.of(), panels);
    }
}
