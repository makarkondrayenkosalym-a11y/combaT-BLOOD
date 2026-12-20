package com.makar.combatblood.client;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.config.CombatBloodConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CombatBloodMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientCombatEffects {
    private ClientCombatEffects() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!CombatBloodConfig.SCREEN_BLOOD_EFFECT.get()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null || player.hurtTime <= 0) {
            return;
        }

        float intensity = Math.min(1.0F, player.hurtTime / 10.0F);
        int alpha = 24 + Math.round(88.0F * intensity);
        int bloodColor = (alpha << 24) | 0x76060C;
        int shadowColor = ((alpha / 2) << 24) | 0x300207;

        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int scale = Math.max(1, Math.min(width, height) / 320);

        // A faint edge tint makes the impact readable without covering the crosshair.
        int edge = Math.max(1, scale * 2);
        graphics.fill(0, 0, width, edge, shadowColor);
        graphics.fill(0, height - edge, width, height, shadowColor);
        graphics.fill(0, 0, edge, height, shadowColor);
        graphics.fill(width - edge, 0, width, height, shadowColor);

        drawDrop(graphics, width / 14, height / 7, scale, bloodColor);
        drawDrop(graphics, width - width / 9, height / 5, scale, bloodColor);
        drawDrop(graphics, width / 10, height - height / 3, scale, shadowColor);
        drawDrop(graphics, width - width / 8, height - height / 4, scale, bloodColor);
        drawDrop(graphics, width / 3, height / 16, scale, shadowColor);
        drawDrop(graphics, width - width / 3, height - height / 12, scale, shadowColor);
    }

    private static void drawDrop(GuiGraphics graphics, int x, int y, int scale, int color) {
        int s = scale;
        graphics.fill(x + 2 * s, y, x + 3 * s, y + 2 * s, color);
        graphics.fill(x + s, y + 2 * s, x + 4 * s, y + 4 * s, color);
        graphics.fill(x, y + 4 * s, x + 5 * s, y + 7 * s, color);
        graphics.fill(x + s, y + 7 * s, x + 4 * s, y + 9 * s, color);
        graphics.fill(x + 2 * s, y + 9 * s, x + 3 * s, y + 11 * s, color);
        graphics.fill(x + 2 * s, y - 2 * s, x + 3 * s, y, color);
    }
}
