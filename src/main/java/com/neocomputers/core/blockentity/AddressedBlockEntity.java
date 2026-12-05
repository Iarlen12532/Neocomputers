package com.neocomputers.core.blockentity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Todo componente tem um endereco UUID estavel, como no OpenComputers. */
public abstract class AddressedBlockEntity extends BlockEntity {
    private UUID address;

    protected AddressedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public UUID getAddress() {
        if (address == null) {
            address = UUID.randomUUID();
            setChanged();
        }
        return address;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (address != null) tag.putUUID("address", address);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (tag.hasUUID("address")) address = tag.getUUID("address");
    }
}
