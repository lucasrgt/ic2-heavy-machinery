package ic2heavymachinery.registration;

import net.minecraft.src.*;
import ic2heavymachinery.*;
import ic2heavymachinery.block.*;
import ic2heavymachinery.item.*;
import ic2heavymachinery.recipe.*;
import ic2heavymachinery.tile.*;
import static ic2heavymachinery.mod_IC2HeavyMachinery.*;

public final class RecipeRegistration {
    private RecipeRegistration() {}
    public static void register() {
        // ======= SMELTING RECIPES =======
        ModLoader.AddSmelting(ID_NICKEL_DUST, new ItemStack(nickelIngot));
        ModLoader.AddSmelting(ID_SILVER_DUST, new ItemStack(silverIngot));
        ModLoader.AddSmelting(ID_PLATINUM_DUST, new ItemStack(platinumIngot));
        ModLoader.AddSmelting(ID_INVAR_BLEND, new ItemStack(invarIngot));
        ModLoader.AddSmelting(ID_ELECTRUM_BLEND, new ItemStack(electrumIngot));
        ModLoader.AddSmelting(ID_NICKEL_ORE, new ItemStack(nickelIngot));
        ModLoader.AddSmelting(ID_SILVER_ORE, new ItemStack(silverIngot));
        ModLoader.AddSmelting(ID_PLATINUM_ORE, new ItemStack(platinumIngot));

        // ======= ALLOY BLENDER RECIPES =======
        IC2HM_RecipesAlloyBlender blenderRecipes = IC2HM_RecipesAlloyBlender.getInstance();
        // 2x Iron Dust + 1x Nickel Dust → 3x Invar Blend
        blenderRecipes.addRecipe(IC2HM_IC2Ref.itemDustIron.shiftedIndex, 2, nickelDust.shiftedIndex, 1,
                new ItemStack(invarBlend, 3));
        // 1x Gold Dust + 1x Silver Dust → 2x Electrum Blend
        blenderRecipes.addRecipe(IC2HM_IC2Ref.itemDustGold.shiftedIndex, 1, silverDust.shiftedIndex, 1,
                new ItemStack(electrumBlend, 2));
        // 3x Copper Dust + 1x Tin Dust → 4x Bronze Dust
        blenderRecipes.addRecipe(IC2HM_IC2Ref.itemDustCopper.shiftedIndex, 3, IC2HM_IC2Ref.itemDustTin.shiftedIndex, 1,
                new ItemStack(IC2HM_IC2Ref.itemDustBronze, 4));

        // ======= HEAVY CRUSHER RECIPES =======
        IC2HM_RecipesHeavyCrusher crusherRecipes = IC2HM_RecipesHeavyCrusher.getInstance();
        // Vanilla ores: 2x yield + 10% byproduct
        crusherRecipes.addRecipe(Block.oreIron.blockID, new ItemStack(IC2HM_IC2Ref.itemDustIron, 2), new ItemStack(nickelDust), 10);
        crusherRecipes.addRecipe(Block.oreGold.blockID, new ItemStack(IC2HM_IC2Ref.itemDustGold, 2), new ItemStack(silverDust), 10);
        // IC2 ores
        crusherRecipes.addRecipe(IC2HM_IC2Ref.blockOreCopper.blockID, new ItemStack(IC2HM_IC2Ref.itemDustCopper, 2), null, 0);
        crusherRecipes.addRecipe(IC2HM_IC2Ref.blockOreTin.blockID, new ItemStack(IC2HM_IC2Ref.itemDustTin, 2), null, 0);
        // IC2HM ores
        crusherRecipes.addRecipe(ID_NICKEL_ORE, new ItemStack(nickelDust, 2), new ItemStack(platinumDust), 5);
        crusherRecipes.addRecipe(ID_SILVER_ORE, new ItemStack(silverDust, 2), null, 0);
        crusherRecipes.addRecipe(ID_PLATINUM_ORE, new ItemStack(platinumDust, 2), new ItemStack(nickelDust), 10);
        crusherRecipes.addRecipe(ID_CINNABAR_ORE, new ItemStack(cinnabarDust, 3), null, 0);
        // Stone → Cobblestone, Cobblestone → Sand (utility)
        crusherRecipes.addRecipe(Block.stone.blockID, new ItemStack(Block.cobblestone), null, 0);
        crusherRecipes.addRecipe(Block.cobblestone.blockID, new ItemStack(Block.sand), null, 0);

        // ======= REAL RECIPES =======

        // Heavy Circuit: Glowstone + Gold Cable + Electrum Ingot + Advanced Circuit
        ModLoader.AddRecipe(new ItemStack(heavyCircuit, 1),
                new Object[] { "GcG", "EAE", "ccc",
                    'G', Item.lightStoneDust,
                    'c', new ItemStack(IC2HM_IC2Ref.itemCable, 1, 2), // Gold Cable
                    'E', electrumIngot,
                    'A', IC2HM_IC2Ref.itemPartCircuitAdv });

        // Alloy Blender: Refined Iron + Piston + Advanced Circuit + Machine Block + MFE
        ModLoader.AddRecipe(new ItemStack(alloyBlender, 1),
                new Object[] { "RPR", "AMA", "RER",
                    'R', IC2HM_IC2Ref.itemIngotAdvIron,
                    'P', Block.pistonBase,
                    'A', IC2HM_IC2Ref.itemPartCircuitAdv,
                    'M', new ItemStack(IC2HM_IC2Ref.blockMachine, 1, 1), // Machine Block
                    'E', new ItemStack(IC2HM_IC2Ref.blockElectric, 1, 1) }); // MFE

        // Heavy Crusher: Diamond + Piston + Heavy Circuit + IC2 Macerator + MFE
        ModLoader.AddRecipe(new ItemStack(heavyCrusher, 1),
                new Object[] { "DPD", "HMH", "DED",
                    'D', Item.diamond,
                    'P', Block.pistonBase,
                    'H', heavyCircuit,
                    'M', new ItemStack(IC2HM_IC2Ref.blockMachine, 1, 3), // Macerator
                    'E', new ItemStack(IC2HM_IC2Ref.blockElectric, 1, 1) }); // MFE

    }
}
