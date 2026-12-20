package com.makar.combatblood.world;

import com.makar.combatblood.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BloodStainBlockEntity extends BlockEntity {
    private int bloodColor = 0x8B1018;
    private long placedAtGameTime;

    public BloodStainBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_STAIN.get(), pos, state);
    }

    public void setBlood(int rgb) {
        bloodColor = rgb & 0xFFFFFF;
        placedAtGameTime = level == null ? 0L : level.getGameTime();
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public int getBloodColor() {
        return bloodColor;
    }

    public long getAgeTicks(Level world) {
        if (world == null || placedAtGameTime <= 0L) {
            return 0L;
        }
        return Math.max(0L, world.getGameTime() - placedAtGameTime);
    }

    public long getAgeSeconds(Level world) {
        return getAgeTicks(world) / 20L;
    }

    public String getFreshnessKey(Level world) {
        long age = getAgeSeconds(world);
        if (age < 10L) {
            return "fresh";
        }
        if (age < 30L) {
            return "wet";
        }
        if (age < 60L) {
            return "drying";
        }
        return "old";
    }

    public int getRenderColor(Level world) {
        int stage = switch (getFreshnessKey(world)) {
            case "fresh" -> 0;
            case "wet" -> 1;
            case "drying" -> 2;
            default -> 3;
        };
        float brightness = switch (stage) {
            case 0 -> 1.0F;
            case 1 -> 0.94F;
            case 2 -> 0.78F;
            default -> 0.62F;
        };
        int red = Math.min(255, Math.round(((bloodColor >> 16) & 0xFF) * brightness));
        int green = Math.min(255, Math.round(((bloodColor >> 8) & 0xFF) * brightness));
        int blue = Math.min(255, Math.round((bloodColor & 0xFF) * brightness));
        return (red << 16) | (green << 8) | blue;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("BloodColor", bloodColor);
        tag.putLong("PlacedAtGameTime", placedAtGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        bloodColor = tag.contains("BloodColor") ? tag.getInt("BloodColor") : 0x8B1018;
        placedAtGameTime = tag.getLong("PlacedAtGameTime");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
