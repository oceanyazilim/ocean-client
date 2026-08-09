/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.screens.EditSystemScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WConfirmedMinus;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.WaypointsModule;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.permissions.Permissions;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class WaypointsTab extends Tab {
    private static final Color GRAY = new Color(200, 200, 200);

    public WaypointsTab() {
        super("Waypoints");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new WaypointsScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof WaypointsScreen;
    }

    private static class WaypointsScreen extends WindowTabScreen {
        private String filterText = "";

        public WaypointsScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            if (!Utils.canUpdate()) {
                add(theme.label("You need to be in a world to view waypoints.")).expandX();
                return;
            }

            // Top Bar Controls: Search & Create
            WHorizontalList topList = add(theme.horizontalList()).expandX().widget();

            topList.add(theme.label("Search:"));
            WTextBox searchBox = topList.add(theme.textBox(filterText)).expandX().widget();
            searchBox.action = () -> {
                filterText = searchBox.get().trim().toLowerCase();
                reloadWidgets();
            };

            WButton createBtn = topList.add(theme.button("Create Waypoint")).widget();
            createBtn.action = () -> mc.setScreen(new EditWaypointScreen(theme, null, this::reloadWidgets));

            WButton moduleSettingsBtn = topList.add(theme.button("Settings")).widget();
            moduleSettingsBtn.action = () -> {
                WaypointsModule module = Modules.get().get(WaypointsModule.class);
                if (module != null) {
                    mc.setScreen(theme.moduleScreen(module));
                }
            };

            add(theme.horizontalSeparator()).expandX();

            // Table of Waypoints
            WTable table = add(theme.table()).expandX().widget();
            initTable(theme, table);
        }

        private void reloadWidgets() {
            clear();
            initWidgets();
        }

        private void initTable(GuiTheme theme, WTable table) {
            table.clear();

            List<Waypoint> waypointsToDisplay = new ArrayList<>();
            for (Waypoint waypoint : Waypoints.get()) {
                if (filterText.isEmpty() || waypoint.name.get().toLowerCase().contains(filterText)) {
                    waypointsToDisplay.add(waypoint);
                }
            }

            if (waypointsToDisplay.isEmpty()) {
                table.add(theme.label("No waypoints found.")).expandX();
                return;
            }

            for (Waypoint waypoint : waypointsToDisplay) {
                boolean validDim = Waypoints.checkDimension(waypoint);

                table.add(new WIcon(waypoint, theme));

                WLabel name = table.add(theme.label(waypoint.name.get())).expandCellX().widget();
                if (!validDim) name.color = GRAY;

                // Dimension & Pos label
                BlockPos pos = waypoint.getPos();
                String posStr = String.format("[%d, %d, %d] (%s)", pos.getX(), pos.getY(), pos.getZ(), waypoint.dimension.get().name());
                WLabel posLabel = table.add(theme.label(posStr)).widget();
                posLabel.color = GRAY;

                WCheckbox visible = table.add(theme.checkbox(waypoint.visible.get())).widget();
                visible.action = () -> {
                    waypoint.visible.set(visible.checked);
                    Waypoints.get().save();
                };

                WButton edit = table.add(theme.button(GuiRenderer.EDIT)).widget();
                edit.action = () -> mc.setScreen(new EditWaypointScreen(theme, waypoint, this::reloadWidgets));

                if (validDim) {
                    WButton gotoB = table.add(theme.button("Goto")).widget();
                    gotoB.action = () -> {
                        if (PathManagers.get().isPathing()) PathManagers.get().stop();
                        PathManagers.get().moveTo(waypoint.getPos());
                    };
                }

                if (mc.player != null && mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    WButton teleportB = table.add(theme.button("TP")).widget();
                    teleportB.action = () -> {
                        BlockPos bpos = waypoint.pos.get();
                        String command = String.format(
                            "/execute in %s run tp %d %d %d",
                            waypoint.dimension.toString(),
                            bpos.getX(),
                            bpos.getY(),
                            bpos.getZ()
                        );
                        ChatUtils.sendPlayerMsg(command, false);
                    };
                }

                WConfirmedMinus remove = table.add(theme.confirmedMinus()).widget();
                remove.action = () -> {
                    Waypoints.get().remove(waypoint);
                    reloadWidgets();
                };

                table.row();
            }
        }
    }

    private static class EditWaypointScreen extends EditSystemScreen<Waypoint> {
        public EditWaypointScreen(GuiTheme theme, Waypoint value, Runnable reload) {
            super(theme, value, reload);
        }

        @Override
        public Waypoint create() {
            return new Waypoint.Builder()
                .pos(Minecraft.getInstance().player != null ? Minecraft.getInstance().player.blockPosition().above(2) : BlockPos.ZERO)
                .dimension(PlayerUtils.getDimension())
                .build();
        }

        @Override
        public boolean save() {
            if (value.name.get().isBlank()) return false;
            Waypoints.get().add(value);
            return true;
        }

        @Override
        public Settings getSettings() {
            return value.settings;
        }
    }

    private static class WIcon extends WWidget {
        private final Waypoint waypoint;
        private final GuiTheme theme;

        public WIcon(Waypoint waypoint, GuiTheme theme) {
            this.waypoint = waypoint;
            this.theme = theme;
        }

        @Override
        protected void onCalculateSize() {
            double s = theme.scale(24);
            width = s;
            height = s;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            renderer.post(() -> waypoint.renderIcon(x, y, 1, width));
        }
    }
}
