package com.makar.combatblood;

import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.registry.ModBlocks;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;

@Mod(CombatBloodMod.MODID)
public class CombatBloodMod {
    public static final String MODID = "combatblood";

    public CombatBloodMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CombatBloodConfig.COMMON_SPEC);
    }
}
