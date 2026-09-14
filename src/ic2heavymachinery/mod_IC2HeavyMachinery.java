package ic2heavymachinery;

import net.minecraft.src.*;
import ic2heavymachinery.block.*;
import ic2heavymachinery.tile.*;
import ic2heavymachinery.item.*;
import ic2heavymachinery.recipe.*;
import ic2heavymachinery.render.*;
import java.util.Random;

public class mod_IC2HeavyMachinery extends BaseMod {

    // === Block IDs ===
    public static final int ID_HEAVY_CRUSHER = 180;
    public static final int ID_HEAVY_PORT = 181;
    // 182 = reserved for future controllers
    public static final int ID_NICKEL_ORE = 183;
    public static final int ID_SILVER_ORE = 184;
    public static final int ID_PLATINUM_ORE = 185;
    public static final int ID_CINNABAR_ORE = 186;
    public static final int ID_ALLOY_BLENDER = 187;
    public static final int ID_ITEM_CABLE_BASIC = 188;
    public static final int ID_ITEM_CABLE_REINFORCED = 189;
    public static final int ID_ITEM_CABLE_ADVANCED = 190;

    // === Item IDs ===
    public static final int ID_NICKEL_DUST = 600;
    public static final int ID_SILVER_DUST = 601;
    public static final int ID_PLATINUM_DUST = 602;
    public static final int ID_CINNABAR_DUST = 603;
    public static final int ID_SULFUR_DUST = 604;
    public static final int ID_INVAR_BLEND = 605;
    public static final int ID_ELECTRUM_BLEND = 606;
    public static final int ID_NICKEL_INGOT = 607;
    public static final int ID_SILVER_INGOT = 608;
    public static final int ID_PLATINUM_INGOT = 609;
    public static final int ID_INVAR_INGOT = 610;
    public static final int ID_ELECTRUM_INGOT = 611;
    public static final int ID_INVAR_PLATE = 612;
    public static final int ID_PLATINUM_PLATE = 613;
    public static final int ID_HEAVY_CIRCUIT = 614;
    public static final int ID_INDUSTRIAL_CIRCUIT = 615;
    public static final int ID_VULCANIZED_RUBBER = 616;
    public static final int ID_SOLID_MERCURY = 617;
    public static final int ID_COKE = 618;
    public static final int ID_TAR = 619;

    // === Block Instances ===
    public static Block heavyCrusher;
    public static Block heavyPort;
    public static Block nickelOre;
    public static Block silverOre;
    public static Block platinumOre;
    public static Block cinnabarOre;
    public static Block alloyBlender;
    public static Block itemCableBasic;
    public static Block itemCableReinforced;
    public static Block itemCableAdvanced;

    // === Render IDs ===
    public static int itemCableRenderID;

    // === Renderer ===
    private static IC2HM_RenderItemCable itemCableRenderer;

    // === Item Instances ===
    public static Item nickelDust;
    public static Item silverDust;
    public static Item platinumDust;
    public static Item cinnabarDust;
    public static Item sulfurDust;
    public static Item invarBlend;
    public static Item electrumBlend;
    public static Item nickelIngot;
    public static Item silverIngot;
    public static Item platinumIngot;
    public static Item invarIngot;
    public static Item electrumIngot;
    public static Item invarPlate;
    public static Item platinumPlate;
    public static Item heavyCircuit;
    public static Item industrialCircuit;
    public static Item vulcanizedRubber;
    public static Item solidMercury;
    public static Item coke;
    public static Item tar;

    public static final String ATLAS = "/blocks/ic2_heavy_machinery.png";

    @Override
    public String Version() {
        return "0.2.0";
    }

    public void ModsLoaded() {
        IC2HM_IC2Ref.init();

        // ======= RENDER IDS =======
        itemCableRenderID = ModLoader.getUniqueBlockModelID(this, true);
        itemCableRenderer = new IC2HM_RenderItemCable();

        ic2heavymachinery.registration.ItemRegistration.register();
        ic2heavymachinery.registration.BlockRegistration.register();
        ic2heavymachinery.registration.RecipeRegistration.register();
        ic2heavymachinery.fractionator.FractionatorRegistration.register();
        ModLoader.SetInGameHook(this, true, true);
        ModLoader.SetInGUIHook(this, true, false);
        System.out.println("[IC2HM] IC2 Heavy Machinery v" + Version() + " loaded!");
    }

    // ======= ORE GENERATION =======
    @Override public void RegisterAnimation(net.minecraft.client.Minecraft client) {
        ic2heavymachinery.render.FractionatorLiquidFX.register();
    }
    @Override public boolean OnTickInGame(net.minecraft.client.Minecraft client) {
        ic2heavymachinery.render.FractionatorAudio.tick(client);
        return true;
    }
    @Override public boolean OnTickInGUI(net.minecraft.client.Minecraft client, GuiScreen screen) {
        if (client.theWorld == null || screen instanceof GuiIngameMenu) ic2heavymachinery.render.FractionatorAudio.stop();
        return true;
    }
    @Override
    public void GenerateSurface(World world, Random random, int chunkX, int chunkZ) {
        // Nickel Ore: Y 5-40, vein size 6, 3 per chunk
        for (int i = 0; i < 3; i++) {
            int x = chunkX + random.nextInt(16);
            int y = 5 + random.nextInt(35);
            int z = chunkZ + random.nextInt(16);
            new WorldGenMinable(ID_NICKEL_ORE, 6).generate(world, random, x, y, z);
        }
        // Silver Ore: Y 5-30, vein size 5, 2 per chunk
        for (int i = 0; i < 2; i++) {
            int x = chunkX + random.nextInt(16);
            int y = 5 + random.nextInt(25);
            int z = chunkZ + random.nextInt(16);
            new WorldGenMinable(ID_SILVER_ORE, 5).generate(world, random, x, y, z);
        }
        // Platinum Ore: Y 5-15, vein size 3, 1 per chunk
        {
            int x = chunkX + random.nextInt(16);
            int y = 5 + random.nextInt(10);
            int z = chunkZ + random.nextInt(16);
            new WorldGenMinable(ID_PLATINUM_ORE, 3).generate(world, random, x, y, z);
        }
        // Cinnabar Ore: Y 10-35, vein size 5, 2 per chunk
        for (int i = 0; i < 2; i++) {
            int x = chunkX + random.nextInt(16);
            int y = 10 + random.nextInt(25);
            int z = chunkZ + random.nextInt(16);
            new WorldGenMinable(ID_CINNABAR_ORE, 5).generate(world, random, x, y, z);
        }
    }

    // ======= CUSTOM BLOCK RENDERING =======
    @Override
    public boolean RenderWorldBlock(RenderBlocks renderer, IBlockAccess world, int x, int y, int z, Block block, int modelID) {
        if (modelID == itemCableRenderID) {
            return itemCableRenderer.renderWorld(renderer, world, x, y, z, block);
        }
        return false;
    }

    @Override
    public void RenderInvBlock(RenderBlocks renderer, Block block, int metadata, int modelID) {
        if (modelID == itemCableRenderID) {
            itemCableRenderer.renderInventory(renderer, block, metadata);
        }
    }
}
