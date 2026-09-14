package net.minecraft.src;

import aero.machineapi.Aero_SideConfig;
import ic2heavymachinery.IC2HM_IC2Ref;
import ic2heavymachinery.mod_IC2HeavyMachinery;
import ic2heavymachinery.tile.*;

/** Regression proof for the existing machines and cable code touched by the refactor. */
public final class IC2HMLegacyFixture {
    private static IC2HM_TileHeavyCrusher crusher;
    private static IC2HM_TileAlloyBlender blender;
    private static IC2HM_TileItemCable cable;
    private static TileEntityChest source,sink;
    private IC2HMLegacyFixture() {}
    public static void start(IC2HMFixture f) {
        World world=f.world; int cx=f.mx-8,cy=f.my,cz=f.mz;
        for(int y=-1;y<=1;y++) for(int z=-2;z<=0;z++) for(int x=-1;x<=1;x++) {
            boolean corner=y!=0 && x!=0 && z!= -1;
            world.setBlockAndMetadataWithNotify(cx+x,cy+y,cz+z,IC2HM_IC2Ref.blockMachine.blockID,corner?12:0);
        }
        world.setBlockWithNotify(cx,cy,cz,mod_IC2HeavyMachinery.heavyCrusher.blockID);
        crusher=(IC2HM_TileHeavyCrusher)world.getBlockTileEntity(cx,cy,cz);
        IC2HMFixture.check(crusher.checkStructure(world,cx,cy,cz),"legacy crusher still forms original 3x3x3 structure");
        crusher.energy=51200;
        crusher.setInventorySlotContents(0,new ItemStack(Block.oreIron));
        crusher.setInventorySlotContents(1,new ItemStack(IC2HM_IC2Ref.blockOreCopper));
        crusher.setInventorySlotContents(2,new ItemStack(IC2HM_IC2Ref.blockOreTin));
        crusher.setInventorySlotContents(3,new ItemStack(Block.stone));
        int bx=f.mx-8,bz=f.mz+4;
        world.setBlockWithNotify(bx,100,bz,mod_IC2HeavyMachinery.alloyBlender.blockID);
        blender=(IC2HM_TileAlloyBlender)world.getBlockTileEntity(bx,100,bz);
        blender.energy=1600;
        blender.setInventorySlotContents(0,new ItemStack(IC2HM_IC2Ref.itemDustIron,2));
        blender.setInventorySlotContents(1,new ItemStack(mod_IC2HeavyMachinery.nickelDust,1));
        int ix=f.mx+8,iz=f.mz-4;
        world.setBlockWithNotify(ix-1,100,iz,Block.chest.blockID);
        world.setBlockWithNotify(ix+1,100,iz,Block.chest.blockID);
        world.setBlockWithNotify(ix,100,iz,mod_IC2HeavyMachinery.itemCableAdvanced.blockID);
        source=(TileEntityChest)world.getBlockTileEntity(ix-1,100,iz); sink=(TileEntityChest)world.getBlockTileEntity(ix+1,100,iz);
        cable=(IC2HM_TileItemCable)world.getBlockTileEntity(ix,100,iz);
        for(int side=0;side<6;side++) cable.setSideMode(side,Aero_SideConfig.TYPE_ITEM,Aero_SideConfig.MODE_NONE);
        cable.setSideMode(4,Aero_SideConfig.TYPE_ITEM,Aero_SideConfig.MODE_INPUT);
        cable.setSideMode(5,Aero_SideConfig.TYPE_ITEM,Aero_SideConfig.MODE_OUTPUT);
        source.setInventorySlotContents(0,new ItemStack(Item.diamond,32));
    }
    public static void midpoint() {
        IC2HMFixture.check(source.getStackInSlot(0)==null && cable.getStackInSlot(0)==null
            && sink.getStackInSlot(0).stackSize==32,"item cable moves real chest inventory with configured sides");
        NBTTagCompound tag=new NBTTagCompound(); blender.writeToNBT(tag);
        IC2HM_TileAlloyBlender restored=(IC2HM_TileAlloyBlender)TileEntity.createAndLoadEntity(tag);
        IC2HMFixture.check(restored.energy==blender.energy && restored.cookTime==blender.cookTime
            && restored.getStackInSlot(0).stackSize==2,"blender NBT inventory and clock survive extraction refactor");
        NBTTagCompound cableTag=new NBTTagCompound(); cable.writeToNBT(cableTag);
        IC2HM_TileItemCable saved=(IC2HM_TileItemCable)TileEntity.createAndLoadEntity(cableTag);
        IC2HMFixture.check(saved.getTransferRate()==64 && saved.getSideMode(4)==Aero_SideConfig.MODE_INPUT
            && saved.getSideMode(5)==Aero_SideConfig.MODE_OUTPUT,"cable tier and routing survive NBT");
    }
    public static void finish() {
        IC2HMFixture.check(blender.energy==0 && blender.cookTime==0 && blender.getStackInSlot(0)==null && blender.getStackInSlot(1)==null
            && blender.getStackInSlot(2).itemID==mod_IC2HeavyMachinery.invarBlend.shiftedIndex && blender.getStackInSlot(2).stackSize==3,"blender real 200 tick recipe unchanged");
        int[] output={IC2HM_IC2Ref.itemDustIron.shiftedIndex,IC2HM_IC2Ref.itemDustCopper.shiftedIndex,IC2HM_IC2Ref.itemDustTin.shiftedIndex,Block.cobblestone.blockID};
        for(int lane=0;lane<4;lane++) IC2HMFixture.check(crusher.getStackInSlot(lane)==null && crusher.getStackInSlot(lane+4).itemID==output[lane]
            && crusher.getStackInSlot(lane+4).stackSize==(lane==3?1:2),"crusher lane recipe "+lane);
        IC2HMFixture.check(crusher.energy==0,"crusher four lanes consume exactly 51200 EU");
        crusher.worldObj.setBlockWithNotify(crusher.xCoord,crusher.yCoord,crusher.zCoord,0);
        IC2HMFixture.check(!crusher.isAddedToEnergyNet(),"crusher removal unregisters EnergyNet");
    }
}
