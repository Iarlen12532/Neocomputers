package com.neocomputers.datacenter;

import net.minecraft.world.level.block.Block;

/** Refrigerador: cada um mantem N data centers da rede em temperatura (config coolerCapacity). */
public class CoolerBlock extends Block implements GridConductor {
    public CoolerBlock(Properties props) { super(props); }
}
