package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.menu.CaseMenu;
import com.neocomputers.core.menu.LaptopMenu;
import com.neocomputers.core.menu.ServerMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(BuiltInRegistries.MENU, NeoComputers.MOD_ID);

    public static final Supplier<MenuType<CaseMenu>> CASE =
            MENUS.register("computer_case", () -> IMenuTypeExtension.create(CaseMenu::new));

    public static final Supplier<MenuType<ServerMenu>> SERVER =
            MENUS.register("server", () -> IMenuTypeExtension.create(ServerMenu::new));

    public static final Supplier<MenuType<LaptopMenu>> LAPTOP =
            MENUS.register("laptop", () -> IMenuTypeExtension.create(LaptopMenu::new));

    private ModMenus() {}
}
