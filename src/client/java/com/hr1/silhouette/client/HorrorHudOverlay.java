package com.hr1.silhouette.client;

import com.hr1.silhouette.horror.HorrorPhase;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.Util;

public final class HorrorHudOverlay {
    private HorrorHudOverlay() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
        HorrorPhase phase = ClientHorrorState.phase();
        if (!phase.isActive()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.getWindow() == null) {
            return;
        }

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        float intensity = ClientHorrorState.intensity();
        float partial = tickCounter.getGameTimeDeltaPartialTick(false);
        float pulse = ClientHorrorState.pulse(850.0F + partial * 40.0F);
        float burst = HorrorClientEffects.vhsBurstStrength();
        int jitterX = HorrorClientEffects.vhsJitterX();
        int jitterY = HorrorClientEffects.vhsJitterY();
        Font font = client.font;
        long vhsTime = HorrorClientEffects.vhsTimeMillis();

        graphics.fill(0, 0, width, height, argb((int) (28 + intensity * 90), 0, 0, 0));
        graphics.fill(0, 0, width, 2, argb((int) (12 + pulse * 26 + intensity * 56), 120, 0, 0));
        graphics.fill(0, height - 2, width, height, argb((int) (12 + pulse * 26 + intensity * 56), 120, 0, 0));

        int cornerAlpha = (int) (8 + intensity * 30);
        graphics.fill(0, 0, 10, height, argb(cornerAlpha, 0, 0, 0));
        graphics.fill(width - 10, 0, width, height, argb(cornerAlpha, 0, 0, 0));
        graphics.fill(0, 0, width, 10, argb(cornerAlpha, 0, 0, 0));
        graphics.fill(0, height - 10, width, height, argb(cornerAlpha, 0, 0, 0));

        int seed = ClientHorrorState.visualSeed() ^ ClientHorrorState.phaseTicks() ^ (int) (vhsTime / 41L);
        int scanlines = 10 + (int) (intensity * 10.0F);
        for (int i = 0; i < scanlines; i++) {
            int y = Math.floorMod(seed + i * 17, height);
            int alpha = 3 + Math.floorMod(seed + i * 7, 7);
            graphics.fill(0, y, width, Math.min(height, y + 1), argb(alpha, 10, 0, 0));
        }

        if (burst > 0.0F) {
            int staticBars = 10 + (int) (burst * 24.0F);
            for (int i = 0; i < staticBars; i++) {
                int barWidth = 8 + Math.floorMod(seed + i * 17, Math.max(1, width / 2 + 1));
                int barHeight = 1 + Math.floorMod(seed / 3 + i * 11, 3);
                int x = Math.floorMod(seed * 29 + i * 97 + jitterX * 13, width);
                int y = Math.floorMod(seed * 11 + i * 53 + jitterY * 9, height);
                int alpha = 20 + Math.floorMod(seed + i * 9, 64);
                graphics.fill(x, y, Math.min(width, x + barWidth), Math.min(height, y + barHeight), argb(alpha, 235, 235, 235));
            }

            graphics.fill(0, Math.min(height - 24, 18 + jitterY), width, Math.min(height, 22 + jitterY), argb((int) (36 + burst * 84), 180, 0, 0));
        }

        if (phase.blocksEscape()) {
            graphics.fill(0, 0, width, height, argb((int) (18 + intensity * 52), 0, 0, 0));
        }

        if (phase == HorrorPhase.ROLE_SWAPPED) {
            graphics.fill(0, 0, width, height, argb((int) (52 + pulse * 90), 10, 0, 0));
        }

        drawCameraLabels(graphics, font, width, height, jitterX, jitterY, vhsTime, burst);
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return ((alpha & 0xFF) << 24)
            | ((red & 0xFF) << 16)
            | ((green & 0xFF) << 8)
            | (blue & 0xFF);
    }

    private static void drawCameraLabels(GuiGraphics graphics, Font font, int width, int height, int jitterX, int jitterY, long vhsTime, float burst) {
        int blink = (int) ((Util.getMillis() / 350L) % 2L);
        int recColor = blink == 0 ? 0xFFE51A1A : 0xFF7B1010;
        graphics.fill(10 + jitterX, 10 + jitterY, 16 + jitterX, 16 + jitterY, recColor);
        graphics.drawString(font, "REC", 20 + jitterX, 9 + jitterY, recColor, true);

        String timecode = formatTimecode(vhsTime);
        int timeX = Math.max(8, width - font.width(timecode) - 10 + jitterX);
        graphics.drawString(font, timecode, timeX, height - 18 + jitterY, 0xFFE8D4B2, true);

        String mode = burst > 0.0F ? "TRACKING" : "SP";
        int modeColor = burst > 0.0F ? 0xFFF0A060 : 0xFFB9A9A1;
        graphics.drawString(font, mode, 10 + jitterX, height - 18 + jitterY, modeColor, false);

        if (burst > 0.0F) {
            String dropout = "VIDEO DROP";
            graphics.drawString(font, dropout, Math.max(8, (width - font.width(dropout)) / 2 + jitterX), 22 + jitterY, 0xFFC8C8C8, false);
        }
    }

    private static String formatTimecode(long millis) {
        long totalSeconds = Math.max(0L, millis / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds / 60L) % 60L;
        long seconds = totalSeconds % 60L;
        long frames = Math.floorMod(millis, 1000L) / 33L;
        return String.format("%02d:%02d:%02d:%02d", hours % 100L, minutes, seconds, frames);
    }
}
