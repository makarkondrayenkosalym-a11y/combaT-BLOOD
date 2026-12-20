package com.makar.combatblood.client;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.registry.ModBlocks;
import com.makar.combatblood.world.BloodStainBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = CombatBloodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.BLOOD_STAIN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.BLOOD_WALL_STAIN.get(), RenderType.cutout());

            Minecraft.getInstance().getBlockColors().register((state, level, pos, tintIndex) -> {
                if (level != null && pos != null
                        && level.getBlockEntity(pos) instanceof BloodStainBlockEntity stain) {
                    return stain.getRenderColor(level);
                }
                return 0x8B1018;
            }, ModBlocks.BLOOD_STAIN.get(), ModBlocks.BLOOD_WALL_STAIN.get());
        });
    }
}
