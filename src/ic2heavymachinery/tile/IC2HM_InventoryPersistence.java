package ic2heavymachinery.tile;

import net.minecraft.src.*;

/** Legacy item-list format shared by the addon's inventory tiles. */
final class IC2HM_InventoryPersistence {
    private IC2HM_InventoryPersistence() {}
    static ItemStack[] read(NBTTagCompound nbt,int size) {
        NBTTagList list=nbt.getTagList("Items");
        ItemStack[] inventory=new ItemStack[size];
        for(int i=0;i<list.tagCount();i++) {
            NBTTagCompound tag=(NBTTagCompound)list.tagAt(i);
            int slot=tag.getByte("Slot")&255;
            if(slot<size) inventory[slot]=new ItemStack(tag);
        }
        return inventory;
    }
    static void write(NBTTagCompound nbt,ItemStack[] inventory) {
        NBTTagList list=new NBTTagList();
        for(int i=0;i<inventory.length;i++) if(inventory[i]!=null) {
            NBTTagCompound tag=new NBTTagCompound(); tag.setByte("Slot",(byte)i);
            inventory[i].writeToNBT(tag); list.setTag(tag);
        }
        nbt.setTag("Items",list);
    }
}
