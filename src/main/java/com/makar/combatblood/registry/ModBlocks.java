package com.makar.combatblood.registry;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.world.BloodStainBlock;
import com.makar.combatblood.world.BloodWallStainBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, CombatBloodMod.MODID);

    public static final RegistryObject<Block> BLOOD_STAIN =
            BLOCKS.register("blood_stain", BloodStainBlock::new);

    public static final RegistryObject<Block> BLOOD_WALL_STAIN =
            BLOCKS.register("blood_wall_stain", BloodWallStainBlock::new);

    private ModBlocks() {
    }
}
