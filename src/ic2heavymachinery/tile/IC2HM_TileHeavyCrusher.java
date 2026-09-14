package ic2heavymachinery.tile;

import net.minecraft.src.*;
import ic2.*;
import ic2heavymachinery.mod_IC2HeavyMachinery;
import ic2heavymachinery.IC2HM_IC2Ref;
import ic2heavymachinery.recipe.IC2HM_RecipesHeavyCrusher;
import aero.machineapi.Aero_ISlotAccess;

public class IC2HM_TileHeavyCrusher extends TileEntity implements IInventory, IEnergySink, Aero_ISlotAccess {

    private ItemStack[] inventory = new ItemStack[12]; // 0-3 input, 4-11 output
    public boolean isFormed = false;

    public int energy = 0;
    public int maxEnergy = 128000; // HV storage
    public int[] processTime = new int[4]; // per-lane progress
    public int maxProcessTime = 200;
    public static final int ENERGY_PER_TICK = 64;
    public static final int MAX_INPUT = 512; // HV

    private boolean addedToEnergyNet = false;

    private final IC2HM_CrusherStructure structure = new IC2HM_CrusherStructure(this);
    private boolean checkedAfterLoad;
    public boolean checkStructure(World world,int x,int y,int z) { return structure.checkStructure(world,x,y,z); }

    @Override
    public void updateEntity() {
        if (worldObj.multiplayerWorld) return;

        // Register with IC2 EnergyNet
        if (!addedToEnergyNet) {
            EnergyNet.getForWorld(worldObj).addTileEntity(this);
            addedToEnergyNet = true;
        }

        // Schedule a block tick to check structure (runs OUTSIDE the TE tick loop)
        if (!checkedAfterLoad) {
            checkedAfterLoad = true;
            worldObj.scheduleBlockUpdate(xCoord, yCoord, zCoord, worldObj.getBlockId(xCoord, yCoord, zCoord), 1);
        }

        if (!isFormed) {
            for (int i = 0; i < 4; i++) processTime[i] = 0;
            return;
        }

        // Process each lane independently
        IC2HM_RecipesHeavyCrusher recipes = IC2HM_RecipesHeavyCrusher.getInstance();
        for (int lane = 0; lane < 4; lane++) {
            IC2HM_RecipesHeavyCrusher.CrushRecipe recipe = (inventory[lane] != null) ? recipes.getRecipe(inventory[lane]) : null;
            if (recipe == null || !canFitInLaneOutput(lane, recipe.mainOutput)) {
                processTime[lane] = 0;
                continue;
            }
            if (energy >= ENERGY_PER_TICK) {
                energy -= ENERGY_PER_TICK;
                processTime[lane]++;
                if (processTime[lane] >= maxProcessTime) {
                    processTime[lane] = 0;
                    processLane(lane, recipe, recipes);
                }
            }
        }
    }

    private void processLane(int lane, IC2HM_RecipesHeavyCrusher.CrushRecipe recipe, IC2HM_RecipesHeavyCrusher recipes) {
        int outSlot = lane + 4;      // main output: 4,5,6,7
        int bySlot = lane + 8;       // byproduct: 8,9,10,11

        // Consume 1 input
        inventory[lane].stackSize--;
        if (inventory[lane].stackSize <= 0) inventory[lane] = null;

        // Place main output
        addToSlot(outSlot, recipe.mainOutput.copy());

        // Roll byproduct
        ItemStack byproduct = recipes.rollByproduct(recipe);
        if (byproduct != null) {
            addToSlot(bySlot, byproduct);
        }
    }

    private boolean canFitInLaneOutput(int lane, ItemStack mainOut) {
        int outSlot = lane + 4;
        if (inventory[outSlot] == null) return true;
        return inventory[outSlot].itemID == mainOut.itemID
            && inventory[outSlot].getItemDamage() == mainOut.getItemDamage()
            && inventory[outSlot].stackSize + mainOut.stackSize <= inventory[outSlot].getMaxStackSize();
    }

    private void addToSlot(int slot, ItemStack stack) {
        if (inventory[slot] == null) {
            inventory[slot] = stack.copy();
        } else if (inventory[slot].itemID == stack.itemID && inventory[slot].getItemDamage() == stack.getItemDamage()) {
            inventory[slot].stackSize += stack.stackSize;
            if (inventory[slot].stackSize > inventory[slot].getMaxStackSize()) {
                inventory[slot].stackSize = inventory[slot].getMaxStackSize();
            }
        }
    }

    // === Aero_ISlotAccess ===
    @Override
    public int[] getInsertSlots() { return new int[]{0, 1, 2, 3}; }
    @Override
    public int[] getExtractSlots() { return new int[]{4, 5, 6, 7, 8, 9, 10, 11}; }

    // === IC2 IEnergySink ===
    @Override
    public boolean isAddedToEnergyNet() { return addedToEnergyNet; }

    @Override
    public void setAddedToEnergyNet(boolean added) { this.addedToEnergyNet = added; }

    @Override
    public boolean acceptsEnergyFrom(TileEntity emitter, Direction direction) {
        return true; // Accept from all sides
    }

    @Override
    public boolean demandsEnergy() { return energy < maxEnergy; }

    @Override
    public int injectEnergy(Direction direction, int amount) {
        if (amount > MAX_INPUT) {
            // Overvoltage — explode
            worldObj.setBlockWithNotify(xCoord, yCoord, zCoord, 0);
            worldObj.createExplosion(null, xCoord, yCoord, zCoord, 3.0F);
            return 0;
        }
        int accepted = Math.min(amount, maxEnergy - energy);
        energy += accepted;
        return amount - accepted;
    }

    // === IInventory ===
    @Override
    public int getSizeInventory() { return inventory.length; }

    @Override
    public ItemStack getStackInSlot(int slot) { return inventory[slot]; }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (inventory[slot] != null) {
            if (inventory[slot].stackSize <= amount) {
                ItemStack stack = inventory[slot];
                inventory[slot] = null;
                return stack;
            }
            ItemStack split = inventory[slot].splitStack(amount);
            if (inventory[slot].stackSize == 0) inventory[slot] = null;
            return split;
        }
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        inventory[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
    }

    @Override
    public String getInvName() { return "Heavy Crusher"; }

    @Override
    public int getInventoryStackLimit() { return 64; }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64.0;
    }

    // === Scaled values for GUI ===
    public int getEnergyScaled(int scale) {
        return maxEnergy > 0 ? energy * scale / maxEnergy : 0;
    }

    public int getCookProgressScaled(int lane, int scale) {
        return maxProcessTime > 0 ? processTime[lane] * scale / maxProcessTime : 0;
    }

    public int getStoredEnergy() { return energy; }
    public int getMaxEnergy() { return maxEnergy; }

    // === NBT ===
    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        isFormed = nbt.getBoolean("Formed");
        structure.formedRotation = nbt.getInteger("FormedRotation");
        structure.wasFormed = nbt.getBoolean("WasFormed");
        energy = nbt.getInteger("Energy");
        for (int i = 0; i < 4; i++) processTime[i] = nbt.getShort("PT" + i);

        NBTTagList items = nbt.getTagList("Items");
        inventory = new ItemStack[12];
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound slot = (NBTTagCompound) items.tagAt(i);
            int idx = slot.getByte("Slot") & 255;
            if (idx < inventory.length) {
                inventory[idx] = new ItemStack(slot);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setBoolean("Formed", isFormed);
        nbt.setInteger("FormedRotation", structure.formedRotation);
        nbt.setBoolean("WasFormed", structure.wasFormed);
        nbt.setInteger("Energy", energy);
        for (int i = 0; i < 4; i++) nbt.setShort("PT" + i, (short) processTime[i]);

        NBTTagList items = new NBTTagList();
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] != null) {
                NBTTagCompound slot = new NBTTagCompound();
                slot.setByte("Slot", (byte) i);
                inventory[i].writeToNBT(slot);
                items.setTag(slot);
            }
        }
        nbt.setTag("Items", items);
    }

    /** Called from BlockHeavyCrusher.onBlockRemoval to clean up EnergyNet and restore ports */
    public void onRemoved() {
        structure.remove(worldObj,xCoord,yCoord,zCoord);
        if (addedToEnergyNet) {
            EnergyNet.getForWorld(worldObj).removeTileEntity(this);
            addedToEnergyNet = false;
        }
    }
}
