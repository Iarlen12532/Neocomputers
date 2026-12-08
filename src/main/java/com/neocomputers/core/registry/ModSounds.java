package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sons do data center (arquivos portados do Create: Datacenter, MIT; veja docs/CREDITOS.md). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, NeoComputers.MOD_ID);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> RACK_HUM = reg("rack_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISK_BEEP = reg("disk_beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> HDD_SEEK = reg("hdd_seek");
    public static final DeferredHolder<SoundEvent, SoundEvent> DATA_READ = reg("data_read");
    public static final DeferredHolder<SoundEvent, SoundEvent> FAN_OVERHEAT = reg("fan_overheat");
    public static final DeferredHolder<SoundEvent, SoundEvent> COOLANT_FLOW = reg("coolant_flow");

    private ModSounds() {}
}
