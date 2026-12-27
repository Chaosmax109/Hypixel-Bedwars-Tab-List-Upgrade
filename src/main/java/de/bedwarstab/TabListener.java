package de.bedwarstab;

import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.chat.ChatReceiveEvent;
import net.labymod.api.event.client.lifecycle.GameTickEvent;
import net.labymod.api.event.client.network.server.ServerJoinEvent;
import net.labymod.api.event.client.network.server.SubServerSwitchEvent;
import net.labymod.api.event.client.world.WorldLoadEvent;

public class TabListener {
    private static final int INTERVAL_TICKS = 5;
    private final BedwarsTabAddon addon;
    private volatile boolean worldChanged;
    private int ticks;

    TabListener(BedwarsTabAddon addon) { this.addon = addon; }

    @Subscribe
    public void onChat(ChatReceiveEvent event) { addon.game().onChat(event.chatMessage().getOriginalPlainText()); }

    @Subscribe
    public void onWorldLoad(WorldLoadEvent event) { worldChanged = true; }

    @Subscribe
    public void onServerJoin(ServerJoinEvent event) { worldChanged = true; }

    @Subscribe
    public void onLobbySwitch(SubServerSwitchEvent event) { worldChanged = true; }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (event.phase() != Phase.POST) return;
        if (worldChanged) {
            worldChanged = false;
            addon.game().reset();
        } else if (++ticks % INTERVAL_TICKS != 0) {
            return;
        } else if (addon.active()) {
            addon.game().update();
            if (addon.game().healthMissing()) addon.writeDebug();
        }
        addon.updateList();
    }
}
