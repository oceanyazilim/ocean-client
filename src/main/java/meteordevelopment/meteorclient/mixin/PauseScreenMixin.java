/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    @Unique
    private Button oceanSettingsButton;

    public PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void onRepositionElements(CallbackInfo ci) {
        int buttonWidth = 120;
        int buttonHeight = 20;
        int x = 6;
        int y = 6;

        if (oceanSettingsButton == null) {
            oceanSettingsButton = addRenderableWidget(
                new Button.Builder(Component.literal("🌊 Ocean Settings"), _ -> {
                    if (minecraft != null) {
                        minecraft.setScreen(null);
                        Tabs.get().getFirst().openScreen(GuiThemes.get());
                    }
                })
                .size(buttonWidth, buttonHeight)
                .build()
            );
        }

        oceanSettingsButton.setPosition(x, y);
    }
}
