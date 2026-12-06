package com.neocomputers.core.entity;

import com.neocomputers.core.block.ChairBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Assento invisivel que prende o jogador na cadeira. */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide
                && (getPassengers().isEmpty() || !(level().getBlockState(blockPosition()).getBlock() instanceof ChairBlock))) {
            discard();
        }
    }
}
