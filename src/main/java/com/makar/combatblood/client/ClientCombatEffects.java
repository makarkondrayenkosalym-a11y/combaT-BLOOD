package com.makar.combatblood.client;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.world.BloodStainBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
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
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null || minecraft.level == null) {
            return;
        }

        if (CombatBloodConfig.SCREEN_BLOOD_EFFECT.get() && player.hurtTime > 0) {
            drawDamageOverlay(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(),
                    event.getWindow().getGuiScaledHeight(), player.hurtTime);
        }

        if (CombatBloodConfig.BLOOD_INSPECTION_HINT.get()
                && minecraft.hitResult instanceof BlockHitResult hit
                && minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof BloodStainBlockEntity stain) {
            drawFreshnessHint(event.getGuiGraphics(), minecraft, hit.getBlockPos(), stain);
        }
    }

    private static void drawFreshnessHint(GuiGraphics graphics, Minecraft minecraft,
                                          BlockPos pos, BloodStainBlockEntity stain) {
        long age = stain.getAgeSeconds(minecraft.level);
        Component freshness = Component.translatable("combatblood.stain.freshness."
                + stain.getFreshnessKey(minecraft.level));
        Component line = Component.translatable("combatblood.stain.hint", freshness, age);
        int x = 8;
        int y = 8;
        int width = minecraft.font.width(line) + 10;
        graphics.fill(x - 3, y - 3, x + width, y + 13, 0xAA16090B);
        graphics.drawString(minecraft.font, line, x + 2, y, 0xFFF0E6E6, true);
    }

    private static void drawDamageOverlay(GuiGraphics graphics, int width, int height, int hurtTime) {
        float intensity = Math.min(1.0F, hurtTime / 10.0F);
        int alpha = 24 + Math.round(88.0F * intensity);
        int bloodColor = (alpha << 24) | 0x76060C;
        int shadowColor = ((alpha / 2) << 24) | 0x300207;
        int scale = Math.max(1, Math.min(width, height) / 320);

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
