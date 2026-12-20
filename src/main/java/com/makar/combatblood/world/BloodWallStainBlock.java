package com.makar.combatblood.world;

import com.makar.combatblood.config.CombatBloodConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.server.level.ServerLevel;

public class BloodWallStainBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PATTERN = IntegerProperty.create("pattern", 0, 23);

    public BloodWallStainBlock() {
        super(Properties.of()
                .noCollission()
                .instabreak()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .sound(SoundType.SLIME_BLOCK));
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PATTERN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PATTERN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BloodStainBlockEntity(pos, state);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, Math.min(200, CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.is(this)) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BloodStainBlockEntity stain) {
            long lifetime = CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20L;
            long age = stain.getAgeTicks(level);
            if (age >= lifetime) {
                level.removeBlock(pos, false);
            } else {
                // Refresh the chunk tint periodically so the stain visibly darkens as it dries.
                level.sendBlockUpdated(pos, state, state, 3);
                level.scheduleTick(pos, this, (int) Math.max(1L, Math.min(200L, lifetime - age)));
            }
        } else {
            level.removeBlock(pos, false);
        }
    }
}
