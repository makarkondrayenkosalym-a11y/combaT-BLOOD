package com.makar.combatblood.registry;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.world.BloodStainBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CombatBloodMod.MODID);

    public static final RegistryObject<BlockEntityType<BloodStainBlockEntity>> BLOOD_STAIN =
            BLOCK_ENTITY_TYPES.register("blood_stain", () -> BlockEntityType.Builder.of(
                    BloodStainBlockEntity::new,
                    ModBlocks.BLOOD_STAIN.get(),
                    ModBlocks.BLOOD_WALL_STAIN.get()
            ).build(null));

    private ModBlockEntities() {
    }
}
