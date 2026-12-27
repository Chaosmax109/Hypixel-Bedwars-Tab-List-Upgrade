package de.bedwarstab;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.labymod.api.Constants;
import net.labymod.api.addon.LabyAddon;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.gui.screen.activity.types.IngameOverlayActivity;
import net.labymod.api.models.addon.annotation.AddonMain;
import net.labymod.api.util.I18n;

@AddonMain
public class BedwarsTabAddon extends LabyAddon<BedwarsTabConfig> {
    /** Labys eigene Tabliste. Nur der Name ist bekannt, die Klasse gehoert nicht zur API. */
    private static final String LABY_LIST = "PlayerListOverlay";
    private Path directory;
    private Game game;
    private StatsService stats;
    private TabActivity activity;
    private IngameOverlayActivity original;
    private boolean failed, hinted;

    @Override protected void enable() {
        labyAPI().widgetRegistry().register(SecretField.class); // muss vor den Einstellungen bekannt sein
        registerSettingCategory();
        directory = Constants.Files.CONFIGS.resolve("bedwarstab");
        game = new Game(this);
        stats = new StatsService(directory.resolve("stats.properties"), () -> configuration().apiKey().get(),
                message -> labyAPI().minecraft().executeOnRenderThread(() -> tell(message)));
        activity = new TabActivity(this);
        labyAPI().hudWidgetRegistry().register(new PhaseWidget(this, Icon.texture(resource("textures/icon.png"))));
        registerListener(new TabListener(this));
        registerCommand(new TabCommand(this));
    }

    @Override protected void onDeactivated() { restore(); }
    @Override protected Class<BedwarsTabConfig> configurationClass() { return BedwarsTabConfig.class; }

    Game game() { return game; }
    StatsService stats() { return stats; }
    boolean active() { return configuration().enabled().get(); }

    private void tell(String key) { displayMessage("\u00a7b[BedwarsTab] \u00a7f" + I18n.translate("bedwarstab." + key)); }

    /** Tauscht Labys Tabliste nur waehrend einer Runde aus. */
    void updateList() {
        boolean custom = labyAPI().config().multiplayer().customPlayerList().get();
        if (active() && game.running() && !failed) {
            if (custom) {
                replace();
                return;
            }
            // Ist Labys Tabliste aus, zeichnet Minecraft seine eigene und beide laegen uebereinander
            if (!hinted) tell("needsLabyList");
            hinted = true;
        }
        restore();
    }

    private void replace() {
        if (original != null) return;
        labyAPI().ingameOverlay().replaceActivities(current -> {
            if (!current.getClass().getSimpleName().equals(LABY_LIST)) return current;
            original = current;
            activity.attach(current);
            return activity;
        });
        if (original == null) {
            failed = true;
            logger().error("Labys Tabliste wurde nicht gefunden, vermutlich hat ein Update sie umbenannt");
            tell("failed");
        }
    }

    private void restore() {
        if (original == null) return;
        IngameOverlayActivity previous = original;
        original = null;
        labyAPI().ingameOverlay().replaceActivities(current -> current == activity ? previous : current);
    }

    /** Nach einem Fehler gilt bis zum Neustart wieder Labys Tabliste. */
    void fail(RuntimeException error) {
        if (failed) return;
        failed = true;
        logger().error("Tabliste konnte nicht gezeichnet werden", error);
        tell("failed");
    }

    /** Schreibt die Rohdaten auf, falls Hypixel sein Format aendert. */
    String writeDebug() {
        List<String> lines = new ArrayList<>();
        lines.add("Runde erkannt: " + game.running() + ", " + game.sidebar());
        lines.add("--- Sidebar");
        lines.addAll(game.sidebarLines());
        lines.add("--- HP");
        lines.addAll(game.healthLines());
        lines.add("--- Tabliste");
        for (Roster.Entry entry : game.entries()) lines.add(entry.formatted() + " | " + entry.name() + " | " + entry.ping() + " | HP " + game.health(entry.name()));
        Path file = directory.resolve("debug.txt");
        try {
            Files.createDirectories(directory);
            Files.write(file, lines);
            return file.toAbsolutePath().toString();
        } catch (IOException e) {
            return e.toString();
        }
    }
}
