package com.neocomputers.datacenter;

import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sem dados: existe so para o renderer girar as ventoinhas. */
public class CoolerBlockEntity extends BlockEntity {
    public CoolerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COOLER.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CoolerBlockEntity be) {
        if (((level.getGameTime() + pos.asLong()) % 100L) == 0L && level.random.nextInt(2) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModSounds.COOLANT_FLOW.get(),
                    SoundSource.BLOCKS, 0.2f, 0.9f + level.random.nextFloat() * 0.2f, false);
        }
    }
}
