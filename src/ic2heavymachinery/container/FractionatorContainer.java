package ic2heavymachinery.container;

import ic2heavymachinery.fractionator.FractionatorTile;
import net.minecraft.src.*;

/** Machine gauges are read-only. The 36 authored slots are the player's real inventory. */
public final class FractionatorContainer extends Container {
    private final FractionatorTile master;
    public FractionatorContainer(InventoryPlayer inventory, FractionatorTile master) {
        this.master = master;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, 9+row*9+col, 8+col*18, 84+row*18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory,col,8+col*18,142));
    }
    public boolean isUsableByPlayer(EntityPlayer player) {
        return master.master() == master && master.getDistanceFrom(player.posX,player.posY,player.posZ) <= 64;
    }
    public ItemStack getStackInSlot(int index) {
        if (index < 0 || index >= slots.size()) return null;
        Slot slot = (Slot)slots.get(index);
        if (!slot.getHasStack()) return null;
        ItemStack current = slot.getStack(), previous = current.copy();
        if (index < 27) func_28125_a(current,27,36,false); else func_28125_a(current,0,27,false);
        if (current.stackSize == previous.stackSize) return null;
        if (current.stackSize == 0) slot.putStack(null); else slot.onSlotChanged();
        slot.onPickupFromSlot(current);
        return previous;
    }
}
