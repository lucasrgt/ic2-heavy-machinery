package net.minecraft.src;

import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.item.FractionatorWrench;

/** Real-world construction and rotation assertions read the exported authored layout. */
public final class IC2HMFixture {
    public static int assertions;
    public final World world;
    public final int mx,my=101,mz;
    public final FractionatorLayout layout=FractionatorLayout.INSTANCE;
    public FractionatorTile address;
    public IC2HMFixture(World world,int x,int z) { this.world=world; mx=x; mz=z; facing(0); }
    public void facing(int f) { address=new FractionatorTile(); address.configure(mx,my,mz,layout.masterX,layout.masterY,layout.masterZ,f); }
    public int x(int x,int z) { return address.worldX(x,z); }
    public int z(int x,int z) { return address.worldZ(x,z); }
    public int y(int y) { return my+y-layout.masterY; }
    public void set(int a,int b,int c,int id,int meta) { world.setBlockAndMetadataWithNotify(x(a,c),y(b),z(a,c),id,meta); }
    public FractionatorTile tile(int a,int b,int c) { return (FractionatorTile)world.getBlockTileEntity(x(a,c),y(b),z(a,c)); }
    public FractionatorTile port(String id) { FractionatorLayout.Port p=layout.port(id); return tile(p.x,p.y,p.z); }
    public int face(String id) { return FractionatorLayout.side(layout.port(id).face,address.facing); }
    public void construct() {
        for(int b=0;b<layout.height;b++) for(int c=0;c<layout.depth;c++) for(int a=0;a<layout.width;a++)
            set(a,b,c,layout.original(a,b,c),0);
    }
    public FractionatorTile form(EntityPlayer player) {
        check(FractionatorRegistration.wrench.onItemUse(new ItemStack(FractionatorWrench.ID,1,0),player,world,mx,my,mz,
              FractionatorLayout.side(3,address.facing)),"native wrench formation "+address.facing);
        FractionatorTile master=tile(layout.masterX,layout.masterY,layout.masterZ);
        check(FractionatorStructure.intact(master),"all sixty cells linked "+address.facing);
        return master;
    }
    public void restored() {
        for(int b=0;b<layout.height;b++) for(int c=0;c<layout.depth;c++) for(int a=0;a<layout.width;a++)
            check(world.getBlockId(x(a,c),y(b),z(a,c))==layout.original(a,b,c),"restored component/air "+a+","+b+","+c);
    }
    public void formationAndPorts(EntityPlayer player) {
        for(int f=0;f<4;f++) {
            facing(f); construct();
            set(0,0,0,Block.dirt.blockID,0);
            check(!FractionatorStructure.form(world,mx,my,mz,f),"wrong material rejected");
            check(world.getBlockId(x(1,0),y(0),z(1,0))==layout.original(1,0,0),"failure atomic");
            set(0,0,0,layout.original(0,0,0),1);
            check(!FractionatorStructure.form(world,mx,my,mz,f),"wrong metadata rejected");
            set(0,0,0,layout.original(0,0,0),0);
            for(int b=0;b<layout.height;b++) for(int c=0;c<layout.depth;c++) for(int a=0;a<layout.width;a++) {
                if(layout.original(a,b,c)!=0) continue;
                set(a,b,c,Block.stone.blockID,0);
                check(!FractionatorStructure.form(world,mx,my,mz,f),"reserved air obstruction rejected");
                set(a,b,c,0,0);
            }
            double px=player.posX,py=player.posY,pz=player.posZ;
            player.setPosition(mx+.5,my,mz+.5);
            world.updateEntityWithOptionalForce(player,false);
            check(!FractionatorStructure.form(world,mx,my,mz,f),"occupied structure rejected");
            player.setPosition(px,py,pz);
            world.updateEntityWithOptionalForce(player,false);
            FractionatorTile master=form(player);
            IC2HMGeometryFixture.verify(this);
            new IC2HMNetworkFixture(this).lever(player);
            int fluidFaces=0;
            for(int b=0;b<layout.height;b++) for(int c=0;c<layout.depth;c++) for(int a=0;a<layout.width;a++) for(int side=0;side<6;side++) {
                FractionatorTile part=tile(a,b,c);
                String type=part.fluid(side);
                if(type!=null) fluidFaces++;
                check(part.fill(side,"test:wrong_fluid",1,false)==0,"wrong fluid rejected even when empty");
                if(type==null) check(part.fill(side,"ic2hm:crude_oil",1,false)==0,"wrong cell/face rejected");
            }
            check(fluidFaces==4,"exactly four fluid port faces");
            check(port("oil_a").fill(face("oil_a"),master.process.oil.fluid,1234,true)==1234 && master.process.oil.amount()==0,"simulation unchanged");
            check(port("oil_a").fill(face("oil_a"),master.process.oil.fluid,1234,false)==1234,"first oil input");
            check(port("oil_b").fill(face("oil_b"),master.process.oil.fluid,766,false)==766 && master.process.oil.amount()==2000,"shared oil tank");
            check(port("water").fill(face("water"),master.process.oil.fluid,100,false)==0,"oil rejected by water");
            check(port("fuel").fill(face("fuel"),master.process.fuel.fluid,100,false)==0,"output cannot accept input");
            check(port("oil_a").drain(face("oil_a"),master.process.oil.fluid,100,false)==0,"input cannot drain");
            FractionatorStructure.dismantle(master,Integer.MIN_VALUE,-1,Integer.MIN_VALUE); restored();
            clear();
        }
    }
    public void clear() {
        for(int a=-8;a<=8;a++) for(int c=-8;c<=8;c++) for(int b=100;b<108;b++) world.setBlockWithNotify(mx+a,b,mz+c,0);
        for(Object value:world.loadedEntityList) if(value instanceof EntityItem) ((EntityItem)value).setEntityDead();
    }
    public static void check(boolean value,String message) { if(!value) throw new AssertionError(message); assertions++; }
}
