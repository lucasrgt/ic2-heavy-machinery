package ic2heavymachinery.fractionator;

import net.minecraft.src.TileEntity;
import ic2heavymachinery.api.IC2HM_FluidPort;

/** Push only typed fuel. Debit the actual committed acceptance, never the simulated quantity. */
public final class FractionatorTransfer {
    private FractionatorTransfer() {}
    public static void pushFuel(FractionatorTile master) {
        FluidTank fuel = master.process.fuel;
        if (fuel.amount() == 0) return;
        FractionatorLayout.Port port = FractionatorLayout.INSTANCE.port("fuel");
        int side = FractionatorLayout.side(port.face, master.facing);
        int x = master.worldX(port.x, port.z), y = master.my + port.y - FractionatorLayout.INSTANCE.masterY;
        int z = master.worldZ(port.x, port.z);
        int tx = x + (side == 4 ? -1 : side == 5 ? 1 : 0);
        int tz = z + (side == 2 ? -1 : side == 3 ? 1 : 0);
        if (!master.worldObj.blockExists(tx, y, tz)) return;
        TileEntity target = master.worldObj.getBlockTileEntity(tx, y, tz);
        if (!(target instanceof IC2HM_FluidPort)) return;
        IC2HM_FluidPort sink = (IC2HM_FluidPort)target;
        int incoming = side ^ 1;
        String type = sink.fluid(incoming);
        if (type != null && !type.equals(fuel.fluid) || type == null && sink.amount(incoming) != 0) return;
        int offer = Math.min(100, fuel.amount());
        int possible = sink.fill(incoming, fuel.fluid, offer, true);
        if (possible < 0 || possible > offer) throw new IllegalStateException("Invalid fluid simulation result");
        if (possible == 0) return;
        int accepted = sink.fill(incoming, fuel.fluid, possible, false);
        if (accepted < 0 || accepted > possible) throw new IllegalStateException("Invalid committed fluid transfer");
        fuel.drain(fuel.fluid, accepted, false);
    }
}
