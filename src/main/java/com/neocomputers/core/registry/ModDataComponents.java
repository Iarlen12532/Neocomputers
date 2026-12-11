package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.data.EepromContent;
import com.neocomputers.core.data.PhoneData;
import com.neocomputers.core.data.PageContent;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> TYPES =
            DeferredRegister.create(BuiltInRegistries.DATA_COMPONENT_TYPE, NeoComputers.MOD_ID);

    public static final Supplier<DataComponentType<EepromContent>> EEPROM = TYPES.register("eeprom", () ->
            DataComponentType.<EepromContent>builder()
                    .persistent(EepromContent.CODEC).networkSynchronized(EepromContent.STREAM_CODEC).build());

    public static final Supplier<DataComponentType<PageContent>> PAGE = TYPES.register("page", () ->
            DataComponentType.<PageContent>builder()
                    .persistent(PageContent.CODEC).networkSynchronized(PageContent.STREAM_CODEC).build());

    public static final Supplier<DataComponentType<PhoneData>> PHONE = TYPES.register("phone", () ->
            DataComponentType.<PhoneData>builder()
                    .persistent(PhoneData.CODEC).networkSynchronized(PhoneData.STREAM_CODEC).build());

    /** ID do disco (HD/SSD): os arquivos ficam em world/neocomputers/disks/ID. */
    public static final Supplier<DataComponentType<String>> DISK = TYPES.register("disk", () ->
            DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8).build());

    private ModDataComponents() {}
}
