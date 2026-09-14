package ic2heavymachinery.fractionator;

import java.io.File;
import ic2heavymachinery.IC2HM_IC2Ref;
import ic2heavymachinery.block.FractionatorBlock;
import ic2heavymachinery.item.*;
import ic2heavymachinery.render.FractionatorRenderer;
import net.minecraft.src.*;
import net.minecraft.client.Minecraft;

public final class FractionatorRegistration {
    public static Block block;
    public static Item empty, oil, water, fuel, wrench;
    private FractionatorRegistration() {}
    public static void register() {
        FractionatorConfig.load(new File(Minecraft.getMinecraftDir(), "config/IC2HeavyMachinery.properties"));
        if (Block.blocksList[FractionatorConfig.blockId] != null)
            throw new IllegalStateException("Fractionator block ID occupied: " + FractionatorConfig.blockId + "; change config/IC2HeavyMachinery.properties");
        for (int id = 620; id <= 624; id++) if (Item.itemsList[id] != null)
            throw new IllegalStateException("IC2 Heavy Machinery item ID occupied: " + id);
        FractionatorIntegration.detect();
        block = FractionatorIntegration.buildCraft
            ? (Block)FractionatorIntegration.instance("ic2heavymachinery.integration.buildcraft.FractionatorPipeBlock") : new FractionatorBlock();
        ModLoader.RegisterBlock(block);
        ModLoader.AddName(block,"Fractionator (formed part)");
        ModLoader.RegisterTileEntity(FractionatorTile.class,"IC2HM_Fractionator",new FractionatorRenderer());
        ModLoader.RegisterTileEntity(FractionatorEnergyTile.class,"IC2HM_FractionatorEnergy",new FractionatorRenderer());
        if (FractionatorIntegration.buildCraft) {
            Class oilTile = FractionatorIntegration.createTile(FractionatorLayout.INSTANCE.port("oil_a")).getClass();
            ModLoader.RegisterTileEntity(oilTile,"IC2HM_FractionatorOil",new FractionatorRenderer());
            Class machineTile = FractionatorIntegration.createTile(FractionatorLayout.INSTANCE.port("water")).getClass();
            ModLoader.RegisterTileEntity(machineTile,"IC2HM_FractionatorMachine",new FractionatorRenderer());
        }
        empty = new FractionatorCanister(620,"ic2hm.canister.empty",IC2HM_IC2Ref.itemCellEmpty);
        oil = new FractionatorCanister(621,"ic2hm.canister.oil",IC2HM_IC2Ref.itemCellCoal);
        water = new FractionatorCanister(622,"ic2hm.canister.water",IC2HM_IC2Ref.itemCellWater);
        fuel = new FractionatorCanister(623,"ic2hm.canister.fuel",IC2HM_IC2Ref.itemCellCoalRef);
        wrench = new FractionatorWrench();
        ModLoader.AddName(empty,"Empty Process Canister"); ModLoader.AddName(oil,"Crude Oil Canister");
        ModLoader.AddName(water,"Water Canister"); ModLoader.AddName(fuel,"Fuel Canister");
        ModLoader.AddName(wrench,"Heavy Assembly Wrench");
        ModLoader.AddRecipe(new ItemStack(empty),new Object[]{" I ","I I"," I ",'I',Item.ingotIron});
        ModLoader.AddRecipe(new ItemStack(wrench),new Object[]{" W "," I "," I ",'I',IC2HM_IC2Ref.itemIngotAdvIron,'W',IC2HM_IC2Ref.itemToolWrench});
        // A standalone route uses IC2 coal cells; BuildCraft oil is an optional alternative supply.
        ModLoader.AddShapelessRecipe(new ItemStack(oil,1,1000),new Object[]{empty,IC2HM_IC2Ref.itemCellCoal});
    }
}
