package com.makar.combatblood;

import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.event.CombatEvents;
import com.makar.combatblood.registry.ModBlockEntities;
import com.makar.combatblood.registry.ModBlocks;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CombatBloodMod.MODID)
public class CombatBloodMod {
    public static final String MODID = "combatblood";

    public CombatBloodMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CombatBloodConfig.COMMON_SPEC);
        CombatEvents.registerOptionalTaczIntegration();
    }
}
