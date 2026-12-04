package net.minecraft.src;

import ic2heavymachinery.api.IC2HM_FluidPort;
import ic2heavymachinery.fractionator.FluidTank;

/** An external mod's typed receiver, placed as an actual tile in the test world. */
public final class IC2HMTankProof extends TileEntity implements IC2HM_FluidPort {
    public FluidTank tank=new FluidTank("ic2hm:fuel",150);
    public boolean untypedWhenEmpty;
    public int commitLimit=Integer.MAX_VALUE;
    public int fill(int side,String fluid,int amount,boolean simulate) {
        return side==5?tank.fill(fluid,simulate?amount:Math.min(amount,commitLimit),simulate):0;
    }
    public int drain(int side,String fluid,int amount,boolean simulate) { return 0; }
    public String fluid(int side) { return untypedWhenEmpty && tank.amount()==0?null:tank.fluid; }
    public int amount(int side) { return tank.amount(); }
    public int capacity(int side) { return tank.capacity; }
}
