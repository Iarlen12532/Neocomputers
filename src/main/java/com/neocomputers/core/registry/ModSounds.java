package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, NeoComputers.MOD_ID);

    public static final Supplier<SoundEvent> RACK_HUM = reg("rack_hum");
    public static final Supplier<SoundEvent> HDD_SEEK = reg("hdd_seek");

    private static Supplier<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, name)));
    }

    private ModSounds() {}
}
