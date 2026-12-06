package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.entity.SeatEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, NeoComputers.MOD_ID);

    public static final Supplier<EntityType<SeatEntity>> SEAT = ENTITIES.register("seat", () ->
            EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f).noSave().noSummon().fireImmune().clientTrackingRange(8).build("seat"));

    private ModEntities() {}
}
