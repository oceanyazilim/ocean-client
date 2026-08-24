/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.discordipc.DiscordIPC;
import meteordevelopment.discordipc.RichPresence;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.orbit.EventHandler;

public class DiscordPresence extends Module {
    private static final RichPresence rpc = new RichPresence();
    private int ticks;
    private boolean lastWasInMainMenu;

    public DiscordPresence() {
        super(Categories.Misc, "discord-presence", "Displays Ocean Client as your presence on Discord.");
        runInMainMenu = true;
    }

    @Override
    public void onActivate() {
        DiscordIPC.start(1539042754301001802L, null);

        rpc.setStart(System.currentTimeMillis() / 1000L);
        rpc.setLargeImage("ocean_client_presence", "Ocean Client");
        rpc.setDetails("Ocean Client");
        rpc.setState("Menüde");

        ticks = 0;
        lastWasInMainMenu = false;
    }

    @Override
    public void onDeactivate() {
        DiscordIPC.stop();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean inMenu = !Utils.canUpdate();
        boolean stateChanged = (inMenu != lastWasInMainMenu);

        if (stateChanged || ticks >= 60) {
            rpc.setDetails("Ocean Client");
            rpc.setState(inMenu ? "Menüde" : "Oynuyor");
            rpc.setLargeImage("ocean_client_presence", "Ocean Client");
            DiscordIPC.setActivity(rpc);

            lastWasInMainMenu = inMenu;
            ticks = 0;
        } else {
            ticks++;
        }
    }

    @EventHandler
    private void onOpenScreen(OpenScreenEvent event) {
        if (!Utils.canUpdate()) {
            ticks = 60;
        }
    }
}
