package de.bedwarstab;

import net.labymod.api.client.chat.command.Command;

/** /bwtab schreibt eine Diagnosedatei. */
public class TabCommand extends Command {
    private final BedwarsTabAddon addon;

    TabCommand(BedwarsTabAddon addon) {
        super("bwtab");
        this.addon = addon;
    }

    @Override public boolean execute(String prefix, String[] arguments) {
        displayMessage("\u00a7b[BedwarsTab] \u00a7f" + addon.writeDebug());
        return true;
    }
}
