package com.makar.combatblood.world;

import com.makar.combatblood.config.CombatBloodConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.PushReaction;

public class BloodStainBlock extends Block {
    public BloodStainBlock() {
        super(Properties.of()
                .noCollission()
                .instabreak()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .sound(SoundType.SLIME_BLOCK));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide && !oldState.is(this)) {
            int lifetime = CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20;
            level.scheduleTick(pos, this, lifetime);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.is(this)) {
            level.removeBlock(pos, false);
        }
    }
}
