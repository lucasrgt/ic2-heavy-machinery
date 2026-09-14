package ic2heavymachinery;

import net.minecraft.src.*;

/**
 * Bridge to IC2's mod_IC2 class via reflection.
 * mod_IC2 is in the default package at runtime, so we can't reference it
 * directly from net.minecraft.src. This class loads fields on demand.
 */
public class IC2HM_IC2Ref {
    public static Block blockMachine;
    public static Block blockElectric;
    public static Item itemDustIron;
    public static Item itemDustGold;
    public static Item itemDustCopper;
    public static Item itemDustTin;
    public static Item itemDustBronze;
    public static Item itemCable;
    public static Item itemPartCircuitAdv;
    public static Item itemIngotAdvIron;
    public static Block blockOreCopper, blockOreTin;
    public static Item itemToolWrench, itemCellCoal, itemCellEmpty, itemCellWater, itemCellCoalRef;

    private static boolean loaded = false;

    public static void init() {
        if (loaded) return;
        try {
            Class<?> ic2;
            try { ic2 = Class.forName("mod_IC2"); }
            catch (ClassNotFoundException namedDevelopment) { ic2 = Class.forName("net.minecraft.src.mod_IC2"); }
            blockMachine = (Block) ic2.getField("blockMachine").get(null);
            blockElectric = (Block) ic2.getField("blockElectric").get(null);
            itemDustIron = (Item) ic2.getField("itemDustIron").get(null);
            itemDustGold = (Item) ic2.getField("itemDustGold").get(null);
            itemDustCopper = (Item) ic2.getField("itemDustCopper").get(null);
            itemDustTin = (Item) ic2.getField("itemDustTin").get(null);
            itemDustBronze = (Item) ic2.getField("itemDustBronze").get(null);
            itemCable = (Item) ic2.getField("itemCable").get(null);
            itemPartCircuitAdv = (Item) ic2.getField("itemPartCircuitAdv").get(null);
            itemIngotAdvIron = (Item) ic2.getField("itemIngotAdvIron").get(null);
            blockOreCopper = (Block) ic2.getField("blockOreCopper").get(null);
            blockOreTin = (Block) ic2.getField("blockOreTin").get(null);
            itemToolWrench = (Item) ic2.getField("itemToolWrench").get(null);
            itemCellCoal = (Item) ic2.getField("itemCellCoal").get(null);
            itemCellEmpty = (Item) ic2.getField("itemCellEmpty").get(null);
            itemCellWater = (Item) ic2.getField("itemCellWater").get(null);
            itemCellCoalRef = (Item) ic2.getField("itemCellCoalRef").get(null);
            if (blockMachine == null || itemDustIron == null || itemToolWrench == null)
                throw new IllegalStateException("IC2 has not initialized");
            Class.forName("aero.modellib.Aero_MeshRenderer");
            loaded = true;
            System.out.println("[IC2HM] IC2 reference loaded successfully");
        } catch (Exception e) {
            throw new IllegalStateException("IC2 Heavy Machinery requires IC2 v1.00 and AeroModelLib 3.0.0 (ModLoader binding)", e);
        }
    }
}
