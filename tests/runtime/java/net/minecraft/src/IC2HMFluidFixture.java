package net.minecraft.src;

import ic2heavymachinery.fractionator.*;

public final class IC2HMFluidFixture {
    private IC2HMFluidFixture() {}
    public static void transfers(IC2HMFixture f,FractionatorTile master,EntityPlayer player) {
        FractionatorTile outlet=f.port("fuel"); int x=outlet.xCoord-1,y=outlet.yCoord,z=outlet.zCoord;
        IC2HMFixture.check(f.face("fuel")==4,"transfer fixture orientation");
        f.world.setBlockWithNotify(x,y,z,Block.chest.blockID);
        IC2HMTankProof receiver=new IC2HMTankProof(); f.world.setBlockTileEntity(x,y,z,receiver);
        int initial=master.process.fuel.amount();
        FractionatorTransfer.pushFuel(master); FractionatorTransfer.pushFuel(master); FractionatorTransfer.pushFuel(master);
        IC2HMFixture.check(receiver.tank.amount()==150 && master.process.fuel.amount()==initial-150,"full external tank accepts only remaining capacity");
        receiver.tank=new FluidTank("minecraft:water",150);
        FractionatorTransfer.pushFuel(master);
        IC2HMFixture.check(receiver.tank.amount()==0 && master.process.fuel.amount()==initial-150,"typed empty water receiver rejects fuel");
        receiver.tank.fill("minecraft:water",50,false); FractionatorTransfer.pushFuel(master);
        IC2HMFixture.check(receiver.tank.amount()==50 && master.process.fuel.amount()==initial-150,"different occupied fluid rejects fuel");
        receiver.tank=new FluidTank("ic2hm:fuel",150); receiver.untypedWhenEmpty=true; receiver.commitLimit=25;
        FractionatorTransfer.pushFuel(master);
        IC2HMFixture.check(receiver.tank.amount()==25 && master.process.fuel.amount()==initial-175,"empty untyped receiver debits actual committed acceptance");
        f.world.setBlockTileEntity(x,y,z,new TileEntityChest()); f.world.setBlockWithNotify(x,y,z,0);
        master.process.fuel.restore(initial);
        containers(f,master,player);
    }
    private static void containers(IC2HMFixture f,FractionatorTile master,EntityPlayer player) {
        ItemStack previous=player.inventory.getCurrentItem(); int slot=player.inventory.currentItem;
        int oil=master.process.oil.amount(),water=master.process.water.amount(),fuel=master.process.fuel.amount();
        player.inventory.setInventorySlotContents(slot,new ItemStack(Item.bucketWater));
        IC2HMFixture.check(!FractionatorContainers.interact(f.port("oil_a"),player,f.face("oil_a")),"water bucket rejected at oil port");
        IC2HMFixture.check(player.inventory.getCurrentItem().itemID==Item.bucketWater.shiftedIndex,"rejected bucket unchanged");
        IC2HMFixture.check(FractionatorContainers.interact(f.port("water"),player,f.face("water"))
            && master.process.water.amount()==water+1000 && player.inventory.getCurrentItem().itemID==Item.bucketEmpty.shiftedIndex,"native water bucket commits once");
        master.process.oil.restore(15950);
        player.inventory.setInventorySlotContents(slot,new ItemStack(FractionatorContainers.OIL,1,100));
        IC2HMFixture.check(FractionatorContainers.interact(f.port("oil_b"),player,f.face("oil_b"))
            && master.process.oil.amount()==16000 && player.inventory.getCurrentItem().getItemDamage()==50,"partial canister fill preserves remainder");
        IC2HMFixture.check(!FractionatorContainers.interact(f.port("oil_a"),player,f.face("oil_a"))
            && player.inventory.getCurrentItem().getItemDamage()==50,"full input tank does not consume canister");
        master.process.oil.restore(0);
        IC2HMFixture.check(FractionatorContainers.interact(f.port("oil_a"),player,f.face("oil_a"))
            && master.process.oil.amount()==50 && player.inventory.getCurrentItem().itemID==FractionatorContainers.EMPTY,"remaining oil empties canister exactly");
        master.process.fuel.restore(750);
        IC2HMFixture.check(FractionatorContainers.interact(f.port("fuel"),player,f.face("fuel"))
            && master.process.fuel.amount()==0 && player.inventory.getCurrentItem().itemID==FractionatorContainers.FUEL
            && player.inventory.getCurrentItem().getItemDamage()==750,"partial fuel extraction preserved in item damage");
        master.process.oil.restore(oil); master.process.water.restore(water); master.process.fuel.restore(fuel);
        player.inventory.setInventorySlotContents(slot,previous);
    }
    public static void teardown(IC2HMFixture f,EntityPlayer player) {
        int[][] broken={{2,1,2},{0,0,0},{2,1,0},{4,3,2}};
        for(int[] point:broken) {
            f.clear(); f.construct(); FractionatorTile master=f.form(player);
            master.process.oil.fill(master.process.oil.fluid,1234,false);
            master.process.water.fill(master.process.water.fluid,567,false);
            master.process.fuel.fill(master.process.fuel.fluid,891,false);
            FractionatorEnergyTile energy=(FractionatorEnergyTile)f.port("energy"); energy.updateEntity();
            IC2HMFixture.check(energy.isAddedToEnergyNet(),"energy connector registered before removal");
            f.set(point[0],point[1],point[2],0,0);
            IC2HMFixture.check(!energy.isAddedToEnergyNet(),"EnergyNet unregisters when any part is broken");
            IC2HMFixture.check(dropped(f.world,621)==1234 && dropped(f.world,622)==567 && dropped(f.world,623)==891,"breaking part preserves exact tank contents once");
            f.set(point[0],point[1],point[2],0,0);
            IC2HMFixture.check(dropped(f.world,621)==1234 && dropped(f.world,622)==567 && dropped(f.world,623)==891,"repeat break cannot duplicate fluids");
            f.set(point[0],point[1],point[2],f.layout.original(point[0],point[1],point[2]),0); f.restored();
        }
        f.clear(); f.construct();
    }
    private static int dropped(World world,int id) {
        int amount=0;
        for(Object value:world.loadedEntityList) if(value instanceof EntityItem) {
            EntityItem item=(EntityItem)value;
            if(!item.isDead && item.item.itemID==id) amount+=item.item.getItemDamage()*item.item.stackSize;
        }
        return amount;
    }
}
