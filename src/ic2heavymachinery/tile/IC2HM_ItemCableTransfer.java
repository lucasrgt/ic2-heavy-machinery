package ic2heavymachinery.tile;

import net.minecraft.src.*;
import aero.machineapi.*;

/** Cable-specific slot routing and bounded inventory insertion. */
final class IC2HM_ItemCableTransfer {
    private IC2HM_ItemCableTransfer() {}
    static boolean canSend(IC2HM_TileItemCable cable, int side, TileEntity te) {
        if (!Aero_SideConfig.canOutput(cable.getSideMode(side))) return false;
        int oppSide = Aero_SideConfig.oppositeSide(side);
        if (te instanceof Aero_ISideConfigurable) {
            int neighborMode = Aero_SideConfig.get(((Aero_ISideConfigurable) te).getSideConfig(), oppSide, Aero_SideConfig.TYPE_ITEM);
            if (!Aero_SideConfig.canInput(neighborMode)) return false;
        }
        // If target declares slot access, it must have insert slots
        if (te instanceof Aero_ISlotAccess) {
            int[] insertSlots = ((Aero_ISlotAccess) te).getInsertSlots();
            if (insertSlots != null && insertSlots.length == 0) return false;
        }
        return true;
    }

    static ItemStack extract(TileEntity tile, int rate) {
        IInventory inventory = (IInventory) tile;
        int[] slots = getExtractSlotsFor(tile);
        int count = slots == null ? inventory.getSizeInventory() : slots.length;
        for (int index = 0; index < count; index++) {
            int slot = slots == null ? index : slots[index];
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null) return inventory.decrStackSize(slot, Math.min(rate, stack.stackSize));
        }
        return null;
    }

    static int[] getExtractSlotsFor(TileEntity te) {
        if (te instanceof Aero_ISlotAccess) return ((Aero_ISlotAccess) te).getExtractSlots();
        if (te instanceof TileEntityFurnace) return new int[]{2};
        return null;
    }

    static int[] getInsertSlotsFor(TileEntity te) {
        if (te instanceof Aero_ISlotAccess) return ((Aero_ISlotAccess) te).getInsertSlots();
        if (te instanceof TileEntityFurnace) return new int[]{0};
        return null;
    }

    static ItemStack addToInventory(IInventory inv, ItemStack stack, int[] slots, int transferRate) {
        // Limit by transfer rate
        int maxToInsert = Math.min(transferRate, stack.stackSize);
        ItemStack toInsert;
        ItemStack remainder = null;
        if (maxToInsert < stack.stackSize) {
            toInsert = new ItemStack(stack.itemID, maxToInsert, stack.getItemDamage());
            remainder = new ItemStack(stack.itemID, stack.stackSize - maxToInsert, stack.getItemDamage());
        } else {
            toInsert = stack;
        }

        ItemStack leftover = insertIntoSlots(inv, toInsert, slots);
        if (leftover != null && remainder != null) {
            remainder.stackSize += leftover.stackSize;
            return remainder;
        }
        if (leftover != null) return leftover;
        return remainder;
    }

    private static ItemStack insertIntoSlots(IInventory inv, ItemStack stack, int[] slots) {
        if (slots != null) {
            for (int i : slots) {
                ItemStack existing = inv.getStackInSlot(i);
                if (existing != null && existing.itemID == stack.itemID && existing.getItemDamage() == stack.getItemDamage()) {
                    int space = existing.getMaxStackSize() - existing.stackSize;
                    if (space > 0) {
                        int toAdd = Math.min(stack.stackSize, space);
                        existing.stackSize += toAdd;
                        stack.stackSize -= toAdd;
                        if (stack.stackSize <= 0) return null;
                    }
                }
            }
            for (int i : slots) {
                if (inv.getStackInSlot(i) == null) {
                    inv.setInventorySlotContents(i, stack);
                    return null;
                }
            }
        } else {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack existing = inv.getStackInSlot(i);
                if (existing != null && existing.itemID == stack.itemID && existing.getItemDamage() == stack.getItemDamage()) {
                    int space = existing.getMaxStackSize() - existing.stackSize;
                    if (space > 0) {
                        int toAdd = Math.min(stack.stackSize, space);
                        existing.stackSize += toAdd;
                        stack.stackSize -= toAdd;
                        if (stack.stackSize <= 0) return null;
                    }
                }
            }
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                if (inv.getStackInSlot(i) == null) {
                    inv.setInventorySlotContents(i, stack);
                    return null;
                }
            }
        }
        return stack;
    }

}
