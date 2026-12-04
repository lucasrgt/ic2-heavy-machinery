package net.minecraft.src;

import ic2.*;
import ic2heavymachinery.fractionator.*;

/** Real IC2 MFSU, glass-fibre cable and vanilla lever, with no replacement energy network. */
public final class IC2HMNetworkFixture {
    private final IC2HMFixture f;
    private int sx,sy,sz,lx,ly,lz;
    public TileEntityElectricMFSU source;
    public TileEntityCable cable;
    public IC2HMNetworkFixture(IC2HMFixture fixture) { f=fixture; }
    public void lever(EntityPlayer player) {
        FractionatorTile p=f.port("redstone"); int side=f.face("redstone");
        lx=p.xCoord+dx(side); ly=p.yCoord; lz=p.zCoord+dz(side);
        IC2HMFixture.check(Block.lever.canPlaceBlockOnSide(f.world,lx,ly,lz,side),"native lever attaches to redstone port");
        f.world.setBlockWithNotify(lx,ly,lz,0);
        f.world.setBlockWithNotify(lx,ly,lz,Block.lever.blockID);
        Block.lever.onBlockPlaced(f.world,lx,ly,lz,side);
        IC2HMFixture.check(!FractionatorSignal.powered(p.master()),"lever initially off");
        toggle(player);
        IC2HMFixture.check(FractionatorSignal.powered(p.master()),"native lever on accepted");
        toggle(player);
        IC2HMFixture.check(!FractionatorSignal.powered(p.master()),"native lever off accepted");
    }
    public void toggle(EntityPlayer player) { Block.lever.blockActivated(f.world,lx,ly,lz,player); }
    public void connect() throws Exception {
        FractionatorEnergyTile port=(FractionatorEnergyTile)f.port("energy");
        int side=f.face("energy"),cx=port.xCoord+dx(side),cz=port.zCoord+dz(side);
        sx=cx+dx(side); sy=port.yCoord; sz=cz+dz(side);
        Class<?> ic2;
        try { ic2=Class.forName("mod_IC2"); } catch(ClassNotFoundException named) { ic2=Class.forName("net.minecraft.src.mod_IC2"); }
        Block cableBlock=(Block)ic2.getField("blockCable").get(null),electric=(Block)ic2.getField("blockElectric").get(null);
        f.world.setBlockAndMetadataWithNotify(cx,sy,cz,cableBlock.blockID,9);
        f.world.setBlockAndMetadataWithNotify(sx,sy,sz,electric.blockID,2);
        cable=(TileEntityCable)f.world.getBlockTileEntity(cx,sy,cz);
        source=(TileEntityElectricMFSU)f.world.getBlockTileEntity(sx,sy,sz);
        IC2HMFixture.check(cable.cableType==9 && source.output==512,"native glass fibre and 512 EU MFSU");
        source.facing=side^1; source.energy=102400; source.onInventoryChanged();
        for(Direction direction:Direction.values()) {
            int[] faces={4,5,0,1,2,3}; boolean expected=faces[direction.ordinal()]==side;
            IC2HMFixture.check(port.acceptsEnergyFrom(cable,direction)==expected,"energy direction contract");
            if(!expected) IC2HMFixture.check(port.injectEnergy(direction,512)==512,"wrong-face packet rejected");
            if(expected) IC2HMFixture.check(port.injectEnergy(direction,513)==513,"overvoltage rejected whole");
        }
        IC2HMFixture.check(port.master().process.energy()==0,"rejected packets did not add EU");
    }
    public void disconnect() { f.world.setBlockWithNotify(sx,sy,sz,0); }
    private static int dx(int side) { return side==4?-1:side==5?1:0; }
    private static int dz(int side) { return side==2?-1:side==3?1:0; }
}
