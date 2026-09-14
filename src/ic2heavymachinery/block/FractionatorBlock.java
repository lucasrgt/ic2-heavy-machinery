package ic2heavymachinery.block;

import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.gui.FractionatorGui;
import ic2heavymachinery.item.FractionatorWrench;
import java.util.*;
import net.minecraft.src.*;

public class FractionatorBlock extends BlockContainer {
    public FractionatorBlock() { super(FractionatorConfig.blockId, 22, Material.iron); setHardness(3); setBlockName("ic2hm.fractionator"); }
    @Override protected TileEntity getBlockEntity() { return new FractionatorTile(); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
    @Override public int idDropped(int metadata, Random random) { return 0; }
    @Override public int quantityDropped(Random random) { return 0; }
    @Override public boolean isBlockSolidOnSide(World world, int x, int y, int z, int side) {
        FractionatorTile tile = tile(world,x,y,z);
        if (tile == null || !tile.configured) return false;
        FractionatorLayout.Port port = tile.port();
        return port != null && port.id.equals("redstone") && FractionatorLayout.side(port.face,tile.facing) == side;
    }
    @Override public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        FractionatorTile tile = tile(world,x,y,z);
        if (tile != null) ic2heavymachinery.render.FractionatorSmoke.emit(tile,random);
    }
    @Override public void getCollidingBoundingBoxes(World world, int x, int y, int z, AxisAlignedBB query, ArrayList boxes) {
        FractionatorTile tile = tile(world, x, y, z);
        if (tile == null || !tile.configured) return;
        for (float[] b : FractionatorGeometry.boxes(tile)) {
            AxisAlignedBB box = AxisAlignedBB.getBoundingBoxFromPool(x+b[0], y+b[1], z+b[2], x+b[3], y+b[4], z+b[5]);
            if (query.intersectsWith(box)) boxes.add(box);
        }
    }
    @Override public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3D start, Vec3D end) {
        FractionatorTile tile = tile(world, x, y, z);
        if (tile == null || !tile.configured) return null;
        MovingObjectPosition closest = null;
        try {
            for (float[] b : FractionatorGeometry.boxes(tile)) {
                setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
                MovingObjectPosition hit = super.collisionRayTrace(world, x, y, z, start, end);
                if (hit != null && (closest == null || hit.hitVec.distanceTo(start) < closest.hitVec.distanceTo(start))) closest = hit;
            }
        } finally { setBlockBounds(0,0,0,1,1,1); }
        return closest;
    }
    @Override public void onBlockRemoval(World world, int x, int y, int z) {
        FractionatorTile tile = tile(world, x, y, z);
        if (tile instanceof FractionatorEnergyTile) ((FractionatorEnergyTile)tile).disconnect();
        if (!world.multiplayerWorld && tile != null && !tile.dismantling && tile.master() != null) {
            int original = FractionatorLayout.INSTANCE.original(tile.lx, tile.ly, tile.lz);
            FractionatorStructure.dismantle(tile, x, y, z);
            if (original != 0) world.entityJoinedWorld(new EntityItem(world, x+.5, y+.5, z+.5, new ItemStack(original,1,0)));
        }
        super.onBlockRemoval(world,x,y,z);
    }
    @Override public boolean blockActivated(World world, int x, int y, int z, EntityPlayer player) {
        ItemStack held = player.inventory.getCurrentItem();
        if (held != null && held.itemID == FractionatorWrench.ID) return false;
        FractionatorTile part = tile(world,x,y,z);
        if (part == null || part.master() == null || world.multiplayerWorld) return false;
        MovingObjectPosition hit = player.rayTrace(6,1);
        if (hit == null || hit.blockX != x || hit.blockY != y || hit.blockZ != z) return false;
        if (FractionatorContainers.interact(part,player,hit.sideHit)) return true;
        if (held != null) return false;
        ModLoader.OpenGUI(player,new FractionatorGui(player.inventory,part.master()));
        return true;
    }
    private static FractionatorTile tile(World world, int x, int y, int z) {
        TileEntity value = world.getBlockTileEntity(x,y,z);
        return value instanceof FractionatorTile ? (FractionatorTile)value : null;
    }
}
