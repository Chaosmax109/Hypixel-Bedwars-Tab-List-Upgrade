package de.bedwarstab;

import java.util.List;
import net.labymod.api.client.gui.hud.binding.category.HudWidgetCategory;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidget;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.text.TextLine;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.util.I18n;

/** Naechste Phase als verschiebbares Widget, auch ohne gedrueckte Tab-Taste. */
public class PhaseWidget extends TextHudWidget<TextHudWidgetConfig> {
    private final BedwarsTabAddon addon;
    private TextLine line;

    PhaseWidget(BedwarsTabAddon addon, Icon icon) {
        super("bedwarsphase");
        this.addon = addon;
        this.icon = icon;
        bindCategory(HudWidgetCategory.INGAME);
    }

    @Override public void load(TextHudWidgetConfig config) {
        super.load(config);
        line = createLine(I18n.translate("bedwarstab.nextPhaseWidget"), text());
    }

    @Override public void onTick(boolean isEditorContext) {
        if (line != null) line.updateAndFlush(text());
    }

    private String text() {
        List<Phase.Upcoming> phases = addon.game().phases(1);
        return phases.isEmpty() ? "Diamond II 5:45" : phases.get(0).label() + " " + Phase.time(phases.get(0).seconds());
    }

    @Override public boolean isVisibleInGame() { return addon.active() && !addon.game().phases(1).isEmpty(); }
}
