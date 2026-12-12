package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.block.LaptopModel;
import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.item.ServerBoardItem;
import com.neocomputers.core.item.ComponentItem.Kind;
import com.neocomputers.core.item.PrintedPageItem;
import com.neocomputers.phone.PhoneItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NeoComputers.MOD_ID);

    public static final DeferredItem<BlockItem> COMPUTER_CASE = ITEMS.registerSimpleBlockItem("computer_case", ModBlocks.COMPUTER_CASE);
    public static final DeferredItem<BlockItem> MONITOR = ITEMS.registerSimpleBlockItem("monitor", ModBlocks.MONITOR);
    public static final DeferredItem<BlockItem> KEYBOARD = ITEMS.registerSimpleBlockItem("keyboard", ModBlocks.KEYBOARD);
    public static final DeferredItem<BlockItem> COMPACT_COMPUTER = ITEMS.registerSimpleBlockItem("compact_computer", ModBlocks.COMPACT_COMPUTER);
    /** Itens de todos os notebooks, na ordem de LaptopModel. */
    public static final java.util.List<DeferredItem<BlockItem>> LAPTOPS = new java.util.ArrayList<>();
    static {
        LaptopModel[] ms = LaptopModel.values();
        for (int i = 0; i < ms.length; i++) {
            LAPTOPS.add(ms[i] == LaptopModel.GAMING ? COMPACT_COMPUTER
                    : ITEMS.registerSimpleBlockItem(ms[i].blockId, ModBlocks.LAPTOPS.get(i)));
        }
    }
    public static final DeferredItem<BlockItem> ROUTER = ITEMS.registerSimpleBlockItem("router", ModBlocks.ROUTER);
    public static final DeferredItem<BlockItem> PRINTER = ITEMS.registerSimpleBlockItem("printer", ModBlocks.PRINTER);
    public static final DeferredItem<BlockItem> CHAIR = ITEMS.registerSimpleBlockItem("chair", ModBlocks.CHAIR);

    public static final DeferredItem<BlockItem> SERVER = ITEMS.registerSimpleBlockItem("server", ModBlocks.SERVER);
    public static final DeferredItem<BlockItem> CELL_ANTENNA = ITEMS.registerSimpleBlockItem("cell_antenna", ModBlocks.CELL_ANTENNA);
    public static final DeferredItem<BlockItem> COOLER = ITEMS.registerSimpleBlockItem("cooler", ModBlocks.COOLER);
    public static final DeferredItem<BlockItem> DATA_CABLE = ITEMS.registerSimpleBlockItem("data_cable", ModBlocks.DATA_CABLE);

    private static DeferredItem<ComponentItem> part(String id, Kind k, int tier, int stack) {
        return ITEMS.registerItem(id, p -> new ComponentItem(p.stacksTo(stack), k, tier));
    }

    public static final DeferredItem<ComponentItem> CPU_1 = part("cpu_1", Kind.CPU, 1, 16);
    public static final DeferredItem<ComponentItem> CPU_2 = part("cpu_2", Kind.CPU, 2, 16);
    public static final DeferredItem<ComponentItem> CPU_3 = part("cpu_3", Kind.CPU, 3, 16);
    public static final DeferredItem<ComponentItem> MEMORY_1 = part("memory_1", Kind.MEMORY, 1, 16);
    public static final DeferredItem<ComponentItem> MEMORY_2 = part("memory_2", Kind.MEMORY, 2, 16);
    public static final DeferredItem<ComponentItem> MEMORY_3 = part("memory_3", Kind.MEMORY, 3, 16);
    public static final DeferredItem<ComponentItem> GPU_1 = part("gpu_1", Kind.GPU, 1, 16);
    public static final DeferredItem<ComponentItem> GPU_2 = part("gpu_2", Kind.GPU, 2, 16);
    public static final DeferredItem<ComponentItem> GPU_3 = part("gpu_3", Kind.GPU, 3, 16);
    public static final DeferredItem<ComponentItem> EEPROM = part("eeprom", Kind.EEPROM, 0, 1);
    public static final DeferredItem<ComponentItem> HDD = part("hdd", Kind.STORAGE, 1, 1);
    public static final DeferredItem<ComponentItem> SSD = part("ssd", Kind.STORAGE, 2, 1);
    public static final DeferredItem<ComponentItem> SSD_PRO = part("ssd_pro", Kind.STORAGE, 3, 1);

    public static final DeferredItem<ServerBoardItem> SERVER_BOARD_COMPUTE =
            ITEMS.registerItem("server_board_compute", p -> new ServerBoardItem(p.stacksTo(16), ServerBoardItem.Kind.COMPUTE));
    public static final DeferredItem<ServerBoardItem> SERVER_BOARD_GRAPHICS =
            ITEMS.registerItem("server_board_graphics", p -> new ServerBoardItem(p.stacksTo(16), ServerBoardItem.Kind.GRAPHICS));
    public static final DeferredItem<ServerBoardItem> SERVER_BOARD_STORAGE =
            ITEMS.registerItem("server_board_storage", p -> new ServerBoardItem(p.stacksTo(16), ServerBoardItem.Kind.STORAGE));
    public static final DeferredItem<ServerBoardItem> SERVER_BOARD_LINK =
            ITEMS.registerItem("server_board_link", p -> new ServerBoardItem(p.stacksTo(16), ServerBoardItem.Kind.LINK));
    public static final DeferredItem<Item> SIM_CARD = ITEMS.registerSimpleItem("sim_card");

    public static final DeferredItem<PrintedPageItem> PRINTED_PAGE =
            ITEMS.registerItem("printed_page", p -> new PrintedPageItem(p.stacksTo(1)));

    public static final DeferredItem<PhoneItem> PHONE =
            ITEMS.registerItem("phone", p -> new PhoneItem(p.stacksTo(1)));

    private ModItems() {}
}
