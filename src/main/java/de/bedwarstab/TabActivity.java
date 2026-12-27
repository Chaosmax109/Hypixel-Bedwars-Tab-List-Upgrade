package de.bedwarstab;

import net.labymod.api.client.gui.screen.Parent;
import net.labymod.api.client.gui.screen.ScreenContext;
import net.labymod.api.client.gui.screen.activity.AutoActivity;
import net.labymod.api.client.gui.screen.activity.types.IngameOverlayActivity;
import net.labymod.api.client.gui.window.Window;
import net.labymod.api.client.scoreboard.TabList;

/** Steht waehrend einer Runde an der Stelle von Labys eigener Tabliste. Zeichnet direkt und braucht daher keine Widgets. */
@AutoActivity
public class TabActivity extends IngameOverlayActivity {
    private static final float MARGIN = 8, STRIP_GAP = 4, STRIP_PAD = 3;
    private final BedwarsTabAddon addon;
    private IngameOverlayActivity original;
    /** null, wenn Laby intern anders aufgebaut ist als erwartet. */
    private LabySelection selection;

    TabActivity(BedwarsTabAddon addon) {
        super(false); // ohne Stylesheets, deren Metadaten nur Labys Gradle-Plugin erzeugt
        this.addon = addon;
    }

    void attach(IngameOverlayActivity original) {
        if (this.original == original) return;
        this.original = original;
        try {
            selection = new LabySelection(original);
        } catch (ReflectiveOperationException | RuntimeException e) {
            selectionFailed(e);
        }
    }

    private void selectionFailed(Exception error) {
        selection = null;
        addon.logger().error("Auswahlmodus der Bedwars-Tabliste ist nicht verfuegbar", error);
    }

    @Override public boolean isVisible() {
        boolean originalVisible = original.isVisible(); // haelt auch Labys eigenen Zustand aktuell
        try {
            if (selection != null) return selection.isListOpen();
        } catch (ReflectiveOperationException e) {
            selectionFailed(e);
        }
        TabList list = addon.labyAPI().minecraft().getTabList();
        return originalVisible && list != null && (list.isVisible() || addon.labyAPI().minecraft().minecraftWindow().isScreenOpened());
    }

    @Override public void render(ScreenContext context) {
        boolean active = false;
        try {
            active = selection != null && selection.isActive();
            if (active && selection.isSessionView()) {
                renderOriginal(context); // zeigt auch Spieler, die den Server verlassen haben
                return;
            }
        } catch (ReflectiveOperationException e) {
            selectionFailed(e);
        }
        if (selection == null && addon.labyAPI().minecraft().minecraftWindow().isScreenOpened()) {
            renderOriginal(context);
            return;
        }
        try {
            draw(context, active);
        } catch (ReflectiveOperationException e) {
            selectionFailed(e);
        } catch (RuntimeException e) {
            addon.fail(e); // sonst wuerde Laby das Spiel beenden
        }
    }

    private void draw(ScreenContext context, boolean active) throws ReflectiveOperationException {
        Window window = addon.labyAPI().minecraft().minecraftWindow();
        LabyPainter painter = new LabyPainter(context.canvas());
        TabRenderer list = new TabRenderer(painter, addon.game().view(), active ? selection.read() : Selection.NONE);
        float maxWidth = window.getScaledWidth() - 2 * MARGIN, maxHeight = window.getScaledHeight() - 2 * MARGIN;
        float wanted = addon.configuration().scale().get() / 100f;
        float strip = 0;
        if (active) {
            strip = selection.prepareStrip(Math.min(list.width * wanted, maxWidth));
            if (strip > 0) strip += 2 * STRIP_PAD;
        }
        float listSpace = maxHeight - (strip > 0 ? strip + STRIP_GAP : 0);
        float scale = Math.min(wanted, Math.min(maxWidth / list.width, listSpace / list.height));
        float left = (window.getScaledWidth() - list.width * scale) / 2;
        painter.place(left, MARGIN, scale);
        list.draw();
        if (!active) return;
        selection.write(left, MARGIN, scale, list.width, list.height, list.rowWidth(), TabRenderer.ROW, list.positions());
        if (strip > 0) {
            float top = MARGIN + list.height * scale + STRIP_GAP, right = left + list.width * scale;
            context.canvas().submitAbsoluteRect(left, top, right, top + strip, TabRenderer.BACKGROUND);
            selection.placeStrip(left, top, right, top + strip);
        }
    }

    /** Dieselben Schritte, mit denen Laby seine Overlays zeichnet. */
    private void renderOriginal(ScreenContext context) {
        Window window = addon.labyAPI().minecraft().minecraftWindow();
        if (original.bounds().getWidth() != window.getScaledWidth() || original.bounds().getHeight() != window.getScaledHeight()) {
            original.resize(window.getScaledWidth(), window.getScaledHeight());
        }
        if (!original.isOpen()) {
            original.load(window);
            original.onOpenScreen();
        }
        original.render(context);
    }

    /** Haelt Namen, Ping und Beziehungen fuer Kontextmenue und Spielerkarte aktuell. */
    @Override public void tick() { if (original.isOpen()) original.tick(); }

    // Ohne Dokument gibt es nichts zu laden oder an die Fenstergroesse anzupassen
    @Override public boolean isOpen() { return true; }
    @Override public void load(Parent parent) { }
    @Override public void reload() { }
    @Override public void onOpenScreen() { }
    @Override public void onCloseScreen() { }
    @Override public void resize(int width, int height) { }
    @Override public void renderOverlay(ScreenContext context) { }
    @Override public void renderHoverComponent(ScreenContext context) { }
}
