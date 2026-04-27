package com.hr1.silhouette.client;

import com.hr1.silhouette.config.SilhouetteConfig;
import com.hr1.silhouette.config.SilhouetteLanguage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SilhouetteIntroScreen extends Screen {
    private static final Component TITLE = Component.literal("Silhouette / Силуэт");
    private final Screen parent;

    public SilhouetteIntroScreen(Screen parent) {
        super(TITLE);
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonWidth = 120;
        int buttonHeight = 20;
        int gap = 8;
        int x = this.width / 2;
        int y = this.height / 2 + 34;

        this.addRenderableWidget(
            Button.builder(Component.literal("Русский"), button -> chooseLanguage(SilhouetteLanguage.RU))
                .bounds(x - buttonWidth - gap / 2, y, buttonWidth, buttonHeight)
                .build()
        );
        this.addRenderableWidget(
            Button.builder(Component.literal("English"), button -> chooseLanguage(SilhouetteLanguage.EN))
                .bounds(x + gap / 2, y, buttonWidth, buttonHeight)
                .build()
        );
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int startY = this.height / 2 - 54;

        graphics.drawCenteredString(this.font, TITLE, centerX, startY, 0xFFFFFF);
        graphics.drawCenteredString(this.font, "WARNING", centerX, startY + 18, 0xFFB04A4A);
        graphics.drawCenteredString(this.font, "ПРЕДУПРЕЖДЕНИЕ", centerX, startY + 30, 0xFFB04A4A);
        graphics.drawCenteredString(this.font, "This mod is a psychological horror experience.", centerX, startY + 52, 0xF0F0F0);
        graphics.drawCenteredString(this.font, "Этот мод - психологический хоррор.", centerX, startY + 66, 0xF0F0F0);
        graphics.drawCenteredString(this.font, "It can change the world, sound, camera, and entity behavior.", centerX, startY + 84, 0xD8D8D8);
        graphics.drawCenteredString(this.font, "Он меняет мир, звук, камеру и поведение сущности.", centerX, startY + 98, 0xD8D8D8);
        graphics.drawCenteredString(this.font, "Choose a language to continue.", centerX, startY + 122, 0xC8C8C8);
        graphics.drawCenteredString(this.font, "Выберите язык, чтобы продолжить.", centerX, startY + 136, 0xC8C8C8);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void chooseLanguage(SilhouetteLanguage language) {
        SilhouetteConfig.selectLanguageAndAcknowledge(language);
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
