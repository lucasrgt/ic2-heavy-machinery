package ic2heavymachinery.fractionator;

public final class FractionatorSignal {
    private FractionatorSignal() {}
    public static boolean powered(FractionatorTile master) {
        FractionatorLayout.Port port = FractionatorLayout.INSTANCE.port("redstone");
        int side = FractionatorLayout.side(port.face,master.facing);
        int x = master.worldX(port.x,port.z)+(side==4?-1:side==5?1:0);
        int z = master.worldZ(port.x,port.z)+(side==2?-1:side==3?1:0);
        int y = master.my+port.y-FractionatorLayout.INSTANCE.masterY;
        return master.worldObj.blockExists(x,y,z) && master.worldObj.isBlockIndirectlyProvidingPowerTo(x,y,z,side);
    }
}
