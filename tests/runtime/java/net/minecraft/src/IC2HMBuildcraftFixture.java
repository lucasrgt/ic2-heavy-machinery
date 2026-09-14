package net.minecraft.src;

import buildcraft.api.Orientations;
import buildcraft.core.ILiquidContainer;
import buildcraft.core.Utils;
import buildcraft.transport.TilePipe;
import ic2heavymachinery.fractionator.*;

/** Loaded only in the BuildCraft variant; fluid advances through actual TilePipe world ticks. */
public final class IC2HMBuildcraftFixture {
    private static TilePipe pipe;
    private static IC2HMFixture fixture;
    private static int supplied;
    private IC2HMBuildcraftFixture() {}
    public static void start(IC2HMFixture f) throws Exception {
        fixture=f;
        for(String id:new String[]{"oil_a","oil_b","water","fuel"}) {
            place(id);
            FractionatorTile port=f.port(id);
            IC2HMFixture.check(Utils.checkPipesConnections(f.world,port.xCoord,port.yCoord,port.zCoord,pipe.xCoord,pipe.yCoord,pipe.zCoord),"physical BC connection "+id);
            IC2HMFixture.check((port instanceof ILiquidContainer)==id.startsWith("oil_"),"legacy oil API exposed only on oil cells");
            remove();
        }
        place("oil_a");
    }
    public static void fill() {
        int side=fixture.face(pipe.xCoord>fixture.mx?"oil_a":"fuel");
        int accepted=pipe.fill(Orientations.values()[side],20);
        IC2HMFixture.check(accepted>=0 && accepted<=20,"actual BC pipe bounds acceptance");
        supplied+=accepted;
    }
    public static void oilDelivered() throws Exception {
        int oil=fixture.port("oil_a").master().process.oil.amount(),remaining=stored();
        System.out.println("BC_OIL_DELIVERY tank="+oil+" pipe="+remaining);
        IC2HMFixture.check(oil>0 && oil+remaining==supplied,"actual BC pipe delivers oil without loss; tank="+oil+" pipe="+remaining+" supplied="+supplied);
        remove(); place("water");
    }
    public static void wrongRejected(String id,String next) throws Exception {
        FractionatorTile port=fixture.port(id);
        IC2HMFixture.check(port.amount(fixture.face(id))==0 && stored()==supplied && supplied>0,"legacy oil cannot enter "+id+" tank");
        remove(); if(next!=null) place(next);
    }
    private static void place(String id) throws Exception {
        supplied=0;
        FractionatorTile port=fixture.port(id); int side=fixture.face(id);
        int x=port.xCoord+(side==4?-1:side==5?1:0),z=port.zCoord+(side==2?-1:side==3?1:0);
        Class<?> transport;
        try { transport=Class.forName("BuildCraftTransport"); } catch(ClassNotFoundException named) { transport=Class.forName("net.minecraft.src.BuildCraftTransport"); }
        Block block=(Block)transport.getField("stonePipeBlock").get(null);
        fixture.world.setBlockWithNotify(x,port.yCoord,z,block.blockID);
        pipe=(TilePipe)fixture.world.getBlockTileEntity(x,port.yCoord,z);
    }
    private static void remove() { fixture.world.setBlockWithNotify(pipe.xCoord,pipe.yCoord,pipe.zCoord,0); }
    private static int stored() {
        // BC 2.1.1's getLiquidQuantity is a stub returning zero; its actual six-sided buffers own the liquid.
        int count=pipe.centerIn+pipe.centerOut;
        for(int value:pipe.sideToCenter) count+=value;
        for(int value:pipe.centerToSide) count+=value;
        return count;
    }
}
