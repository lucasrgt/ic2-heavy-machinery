package ic2heavymachinery.fractionator;

import net.minecraft.src.*;

/** Reusable canisters carry exact integer mB in item damage, supported by Beta's native item persistence. */
public final class FractionatorContainers {
    public static final int EMPTY = 620, OIL = 621, WATER = 622, FUEL = 623;
    private FractionatorContainers() {}
    public static boolean interact(FractionatorTile part, EntityPlayer player, int side) {
        ItemStack held = player.inventory.getCurrentItem();
        if (held == null || held.stackSize != 1 || part.worldObj.multiplayerWorld) return false;
        if (held.itemID == Item.bucketWater.shiftedIndex) {
            if (part.fill(side, "minecraft:water", 1000, true) != 1000) return false;
            part.fill(side, "minecraft:water", 1000, false);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Item.bucketEmpty));
            return true;
        }
        if (held.itemID == EMPTY) {
            String fluid = part.fluid(side);
            int amount = part.drain(side, fluid, 1000, true);
            if (amount <= 0) return false;
            int item = item(fluid);
            if (item < 0) return false;
            part.drain(side, fluid, amount, false);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(item, 1, amount));
            return true;
        }
        String fluid = type(held.itemID);
        int amount = held.getItemDamage();
        if (fluid == null || amount <= 0 || amount > 16000) return false;
        int accepted = part.fill(side, fluid, amount, false);
        if (accepted == 0) return false;
        held.setItemDamage(amount - accepted);
        if (accepted == amount) player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(EMPTY, 1, 0));
        return true;
    }
    public static String type(int item) {
        switch (item) { case OIL: return "ic2hm:crude_oil"; case WATER: return "minecraft:water"; case FUEL: return "ic2hm:fuel"; default: return null; }
    }
    private static int item(String type) {
        for (int id = OIL; id <= FUEL; id++) if (type(id).equals(type)) return id;
        return -1;
    }
    public static void dropTanks(FractionatorTile master) {
        FluidTank[] tanks = {master.process.oil, master.process.water, master.process.fuel};
        for (FluidTank tank : tanks) {
            int amount = tank.amount();
            if (amount == 0) continue;
            ItemStack stack = new ItemStack(item(tank.fluid), 1, amount);
            EntityItem dropped = new EntityItem(master.worldObj, master.mx+.5, master.my+.5, master.mz+.5, stack);
            if (!master.worldObj.entityJoinedWorld(dropped)) throw new IllegalStateException("Cannot preserve fractionator fluid drop");
            tank.drain(tank.fluid, amount, false);
        }
    }
}
