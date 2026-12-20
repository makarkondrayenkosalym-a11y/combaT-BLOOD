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
    private String creatureDescriptionId = "";
    private int woundSeverity;
    private boolean fatalWound;

    public BloodStainBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_STAIN.get(), pos, state);
    }

    public void setBlood(int rgb) {
        setBlood(rgb, null, 0, false);
    }

    public void setBlood(int rgb, String descriptionId, int severity, boolean fatal) {
        bloodColor = rgb & 0xFFFFFF;
        placedAtGameTime = level == null ? 0L : level.getGameTime();
        if (descriptionId != null && !descriptionId.isBlank()) {
            creatureDescriptionId = descriptionId;
            woundSeverity = Math.max(0, Math.min(3, severity));
            fatalWound = fatal;
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public String getCreatureDescriptionId() { return creatureDescriptionId; }
    public int getWoundSeverity() { return woundSeverity; }
    public boolean isFatalWound() { return fatalWound; }

    public int getBloodColor() {
        return bloodColor;
    }

    public long getAgeTicks(Level world) {
        if (world == null) {
            return 0L;
        }
        return Math.max(0L, world.getGameTime() - placedAtGameTime);
    }

    public long getAgeSeconds(Level world) {
        return getAgeTicks(world) / 20L;
    }

    public String getFreshnessKey(Level world) {
        long age = getAgeSeconds(world);
        if (age < 5L) return "fresh";
        if (age < 20L) return "wet";
        if (age < 60L) return "drying";
        if (age < 180L) return "dry";
        return "old";
    }

    public int getRenderColor() {
        Level world = this.level;
        int stage = switch (getFreshnessKey(world)) {
            case "fresh" -> 0;
            case "wet" -> 1;
            case "drying" -> 2;
            case "dry" -> 3;
            default -> 4;
        };
        float brightness = switch (stage) {
            case 0 -> 1.0F;
            case 1 -> 0.96F;
            case 2 -> 0.86F;
            case 3 -> 0.72F;
            default -> 0.58F;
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
        tag.putString("CreatureDescriptionId", creatureDescriptionId);
        tag.putInt("WoundSeverity", woundSeverity);
        tag.putBoolean("FatalWound", fatalWound);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        bloodColor = tag.contains("BloodColor") ? tag.getInt("BloodColor") : 0x8B1018;
        placedAtGameTime = tag.getLong("PlacedAtGameTime");
        creatureDescriptionId = tag.getString("CreatureDescriptionId");
        woundSeverity = Math.max(0, Math.min(3, tag.getInt("WoundSeverity")));
        fatalWound = tag.getBoolean("FatalWound");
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
