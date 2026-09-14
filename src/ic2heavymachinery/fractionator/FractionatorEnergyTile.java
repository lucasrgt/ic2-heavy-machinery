package ic2heavymachinery.fractionator;

import ic2.*;
import net.minecraft.src.TileEntity;

/** The sole EnergyNet participant is the authored HV connector cell. */
public final class FractionatorEnergyTile extends FractionatorTile implements IEnergySink {
    private boolean registered;
    @Override public void updateEntity() {
        super.updateEntity();
        if (worldObj.multiplayerWorld) return;
        if (master() == null) { disconnect(); return; }
        if (!registered) EnergyNet.getForWorld(worldObj).addTileEntity(this);
    }
    public void disconnect() {
        if (registered && worldObj != null) EnergyNet.getForWorld(worldObj).removeTileEntity(this);
        registered = false;
    }
    @Override public void func_31005_i() { disconnect(); super.func_31005_i(); }
    public boolean isAddedToEnergyNet() { return registered; }
    public void setAddedToEnergyNet(boolean value) { registered = value; }
    private boolean accepts(Direction direction) {
        FractionatorLayout.Port port = port();
        if (port == null || !port.id.equals("energy") || direction == null) return false;
        int[] sides = {4, 5, 0, 1, 2, 3};
        return sides[direction.ordinal()] == FractionatorLayout.side(port.face, facing);
    }
    public boolean acceptsEnergyFrom(TileEntity emitter, Direction direction) {
        return master() != null && accepts(direction);
    }
    public boolean demandsEnergy() {
        FractionatorTile master = master();
        return master != null && master.process.demand() > 0;
    }
    public int injectEnergy(Direction direction, int amount) {
        FractionatorTile master = master();
        if (master == null || !accepts(direction) || worldObj.multiplayerWorld) return amount;
        int unused = master.process.inject(amount);
        if (unused != amount) master.onInventoryChanged();
        return unused;
    }
}
