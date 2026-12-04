package ic2heavymachinery.registration;

import net.minecraft.src.*;
import ic2heavymachinery.*;
import ic2heavymachinery.block.*;
import ic2heavymachinery.item.*;
import ic2heavymachinery.recipe.*;
import ic2heavymachinery.tile.*;
import static ic2heavymachinery.mod_IC2HeavyMachinery.*;

public final class BlockRegistration {
    private BlockRegistration() {}
    public static void register() {
        // ======= BLOCKS =======
        heavyCrusher = new IC2HM_BlockHeavyCrusher(ID_HEAVY_CRUSHER);
        heavyPort = new IC2HM_BlockHeavyPort(ID_HEAVY_PORT); // textures hardcoded per metadata (red=energy, green=item, blue=fluid)
        nickelOre = new IC2HM_BlockOre(ID_NICKEL_ORE, 9, true, "nickelOre");
        silverOre = new IC2HM_BlockOre(ID_SILVER_ORE, 10, true, "silverOre");
        platinumOre = new IC2HM_BlockOre(ID_PLATINUM_ORE, 11, true, "platinumOre");
        cinnabarOre = new IC2HM_BlockOre(ID_CINNABAR_ORE, 12, false, "cinnabarOre");
        ((IC2HM_BlockOre) cinnabarOre).setDrop(ID_CINNABAR_DUST, 2);
        alloyBlender = new IC2HM_BlockAlloyBlender(ID_ALLOY_BLENDER);
        itemCableBasic = new IC2HM_BlockItemCable(ID_ITEM_CABLE_BASIC, 0, 64).setBlockName("itemCableBasic");
        itemCableReinforced = new IC2HM_BlockItemCable(ID_ITEM_CABLE_REINFORCED, 1, 65).setBlockName("itemCableReinforced");
        itemCableAdvanced = new IC2HM_BlockItemCable(ID_ITEM_CABLE_ADVANCED, 2, 66).setBlockName("itemCableAdvanced");

        ModLoader.RegisterBlock(heavyCrusher);
        ModLoader.RegisterBlock(heavyPort);
        ModLoader.RegisterBlock(nickelOre);
        ModLoader.RegisterBlock(silverOre);
        ModLoader.RegisterBlock(platinumOre);
        ModLoader.RegisterBlock(cinnabarOre);
        ModLoader.RegisterBlock(alloyBlender);
        ModLoader.RegisterBlock(itemCableBasic);
        ModLoader.RegisterBlock(itemCableReinforced);
        ModLoader.RegisterBlock(itemCableAdvanced);

        ModLoader.AddName(heavyCrusher, "Heavy Crusher Controller");
        ModLoader.AddName(heavyPort, "Heavy Port");
        ModLoader.AddName(nickelOre, "Nickel Ore");
        ModLoader.AddName(silverOre, "Silver Ore");
        ModLoader.AddName(platinumOre, "Platinum Ore");
        ModLoader.AddName(cinnabarOre, "Cinnabar Ore");
        ModLoader.AddName(alloyBlender, "Alloy Blender");
        ModLoader.AddName(itemCableBasic, "Item Cable");
        ModLoader.AddName(itemCableReinforced, "Reinforced Item Cable");
        ModLoader.AddName(itemCableAdvanced, "Advanced Item Cable");

        // ======= TILE ENTITIES =======
        ModLoader.RegisterTileEntity(IC2HM_TileAlloyBlender.class, "IC2HM_AlloyBlender");
        ModLoader.RegisterTileEntity(IC2HM_TileHeavyCrusher.class, "IC2HM_HeavyCrusher");
        ModLoader.RegisterTileEntity(IC2HM_TileHeavyPort.class, "IC2HM_ItemPort");
        ModLoader.RegisterTileEntity(IC2HM_TileEnergyPort.class, "IC2HM_EnergyPort");
        ModLoader.RegisterTileEntity(IC2HM_TileItemCable.class, "IC2HM_ItemCable");

    }
}
