package ic2heavymachinery.fractionator;

import net.minecraft.src.*;
import ic2heavymachinery.api.IC2HM_FluidPort;

/** Parts store addresses; only the controller owns tanks, energy and the recipe clock. */
public class FractionatorTile extends TileEntity implements IC2HM_FluidPort {
    public int mx, my, mz, lx, ly, lz, facing;
    public boolean configured, dismantling;
    public final FractionatorProcess process = new FractionatorProcess();
    public void configure(int x, int y, int z, int a, int b, int c, int direction) {
        mx = x; my = y; mz = z; lx = a; ly = b; lz = c; facing = direction; configured = true;
        onInventoryChanged();
    }
    public boolean isMaster() { return configured && xCoord == mx && yCoord == my && zCoord == mz; }
    public FractionatorTile master() {
        if (!configured || worldObj == null || !worldObj.blockExists(mx, my, mz)) return null;
        TileEntity value = worldObj.getBlockTileEntity(mx, my, mz);
        if (!(value instanceof FractionatorTile)) return null;
        FractionatorTile master = (FractionatorTile)value;
        return master.isMaster() && master.facing == facing && !master.dismantling ? master : null;
    }
    public int worldX(int x, int z) {
        FractionatorLayout l = FractionatorLayout.INSTANCE;
        return mx + FractionatorLayout.dx(x - l.masterX, z - l.masterZ, facing);
    }
    public int worldZ(int x, int z) {
        FractionatorLayout l = FractionatorLayout.INSTANCE;
        return mz + FractionatorLayout.dz(x - l.masterX, z - l.masterZ, facing);
    }
    @Override public void updateEntity() {
        if (!isMaster() || dismantling || worldObj.multiplayerWorld) return;
        boolean intact = FractionatorStructure.intact(this);
        boolean powered = FractionatorSignal.powered(this);
        process.tick(intact, powered, FractionatorConfig.recipe);
        if (intact) FractionatorTransfer.pushFuel(this);
        onInventoryChanged();
    }
    public FractionatorLayout.Port port() { return FractionatorLayout.INSTANCE.port(lx, ly, lz); }
    private FluidTank tank(int side) {
        FractionatorTile master = master();
        FractionatorLayout.Port port = port();
        if (master == null || port == null || FractionatorLayout.side(port.face, facing) != side) return null;
        if (port.id.startsWith("oil_")) return master.process.oil;
        if (port.id.equals("water")) return master.process.water;
        if (port.id.equals("fuel")) return master.process.fuel;
        return null;
    }
    public int fill(int side, String fluid, int amount, boolean simulate) {
        FluidTank tank = tank(side);
        if (tank == null || tank == master().process.fuel || worldObj.multiplayerWorld) return 0;
        int accepted = tank.fill(fluid, amount, simulate);
        if (!simulate && accepted > 0) master().onInventoryChanged();
        return accepted;
    }
    public int drain(int side, String fluid, int amount, boolean simulate) {
        FluidTank tank = tank(side);
        if (tank == null || tank != master().process.fuel || worldObj.multiplayerWorld) return 0;
        int removed = tank.drain(fluid, amount, simulate);
        if (!simulate && removed > 0) master().onInventoryChanged();
        return removed;
    }
    public String fluid(int side) { FluidTank tank = tank(side); return tank == null ? null : tank.fluid; }
    public int amount(int side) { FluidTank tank = tank(side); return tank == null ? 0 : tank.amount(); }
    public int capacity(int side) { FluidTank tank = tank(side); return tank == null ? 0 : tank.capacity; }
    @Override public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Configured", configured);
        tag.setInteger("MasterX", mx); tag.setInteger("MasterY", my); tag.setInteger("MasterZ", mz);
        tag.setInteger("LocalX", lx); tag.setInteger("LocalY", ly); tag.setInteger("LocalZ", lz); tag.setInteger("Facing", facing);
        if (isMaster()) FractionatorPersistence.write(process, tag);
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        mx = tag.getInteger("MasterX"); my = tag.getInteger("MasterY"); mz = tag.getInteger("MasterZ");
        lx = tag.getInteger("LocalX"); ly = tag.getInteger("LocalY"); lz = tag.getInteger("LocalZ"); facing = tag.getInteger("Facing");
        FractionatorLayout l = FractionatorLayout.INSTANCE;
        configured = tag.getBoolean("Configured") && lx >= 0 && lx < l.width && ly >= 0 && ly < l.height
            && lz >= 0 && lz < l.depth && facing >= 0 && facing < 4;
        if (isMaster()) FractionatorPersistence.read(process, tag);
    }
}
