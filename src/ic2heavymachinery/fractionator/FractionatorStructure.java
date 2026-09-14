package ic2heavymachinery.fractionator;

import net.minecraft.src.*;

/** Transactional formation and teardown over the exported construction cells. */
public final class FractionatorStructure {
    private static final FractionatorLayout L = FractionatorLayout.INSTANCE;
    private FractionatorStructure() {}
    public static boolean form(World world, int mx, int my, int mz, int facing) {
        if (world.multiplayerWorld || facing < 0 || facing > 3 || my < L.masterY || my - L.masterY + L.height > 128) return false;
        FractionatorTile address = new FractionatorTile();
        address.configure(mx, my, mz, L.masterX, L.masterY, L.masterZ, facing);
        for (int y = 0; y < L.height; y++) for (int z = 0; z < L.depth; z++) for (int x = 0; x < L.width; x++) {
            int wx = address.worldX(x, z), wy = my + y - L.masterY, wz = address.worldZ(x, z);
            if (!world.blockExists(wx, wy, wz) || world.getBlockId(wx, wy, wz) != L.original(x, y, z)
                    || world.getBlockMetadata(wx, wy, wz) != 0 || world.getBlockTileEntity(wx, wy, wz) != null) return false;
            if (!world.getEntitiesWithinAABB(EntityLiving.class, AxisAlignedBB.getBoundingBoxFromPool(wx, wy, wz, wx+1, wy+1, wz+1)).isEmpty()) return false;
        }
        int attempted = 0;
        try {
            for (int y = 0; y < L.height; y++) for (int z = 0; z < L.depth; z++) for (int x = 0; x < L.width; x++) {
                int wx = address.worldX(x, z), wy = my + y - L.masterY, wz = address.worldZ(x, z);
                FractionatorTile tile = FractionatorIntegration.createTile(L.port(x, y, z));
                tile.configure(mx, my, mz, x, y, z, facing);
                attempted++;
                if (!world.setBlockAndMetadata(wx, wy, wz, FractionatorConfig.blockId, facing)) throw new IllegalStateException("Formation write rejected");
                world.setBlockTileEntity(wx, wy, wz, tile);
            }
        } catch (RuntimeException error) {
            restore(world, address, Integer.MIN_VALUE, -1, Integer.MIN_VALUE);
            // Also restore a block whose write succeeded before tile installation failed.
            for (int index = 0; index < attempted; index++) {
                int x = index % L.width, z = index / L.width % L.depth, y = index / (L.width*L.depth);
                int wx = address.worldX(x, z), wy = my+y-L.masterY, wz = address.worldZ(x, z);
                if (world.getBlockId(wx, wy, wz) == FractionatorConfig.blockId)
                    world.setBlockWithNotify(wx, wy, wz, L.original(x, y, z));
            }
            throw error;
        }
        world.markBlocksDirty(mx-5, my-1, mz-5, mx+5, my+L.height, mz+5);
        return true;
    }
    public static boolean intact(FractionatorTile master) {
        if (!master.isMaster() || master.dismantling) return false;
        for (int y = 0; y < L.height; y++) for (int z = 0; z < L.depth; z++) for (int x = 0; x < L.width; x++) {
            int wx = master.worldX(x, z), wy = master.my + y - L.masterY, wz = master.worldZ(x, z);
            if (!master.worldObj.blockExists(wx, wy, wz)) return false;
            TileEntity value = master.worldObj.getBlockTileEntity(wx, wy, wz);
            if (!(value instanceof FractionatorTile) || master.worldObj.getBlockId(wx, wy, wz) != FractionatorConfig.blockId) return false;
            FractionatorTile tile = (FractionatorTile)value;
            if (!tile.configured || tile.mx != master.mx || tile.my != master.my || tile.mz != master.mz
                    || tile.lx != x || tile.ly != y || tile.lz != z || tile.facing != master.facing) return false;
        }
        return true;
    }
    public static void dismantle(FractionatorTile part, int brokenX, int brokenY, int brokenZ) {
        FractionatorTile master = part.master();
        if (master == null || master.worldObj.multiplayerWorld) return;
        master.dismantling = true;
        FractionatorContainers.dropTanks(master);
        restore(master.worldObj, master, brokenX, brokenY, brokenZ);
    }
    private static void restore(World world, FractionatorTile master, int brokenX, int brokenY, int brokenZ) {
        // Mark every owned tile before removing any, so recursive removal callbacks cannot duplicate drops.
        for (int y = 0; y < L.height; y++) for (int z = 0; z < L.depth; z++) for (int x = 0; x < L.width; x++) {
            TileEntity value = world.getBlockTileEntity(master.worldX(x, z), master.my+y-L.masterY, master.worldZ(x, z));
            if (owned(value, master)) ((FractionatorTile)value).dismantling = true;
        }
        for (int y = 0; y < L.height; y++) for (int z = 0; z < L.depth; z++) for (int x = 0; x < L.width; x++) {
            int wx = master.worldX(x, z), wy = master.my+y-L.masterY, wz = master.worldZ(x, z);
            if (wx == brokenX && wy == brokenY && wz == brokenZ) continue;
            if (owned(world.getBlockTileEntity(wx, wy, wz), master)) world.setBlockWithNotify(wx, wy, wz, L.original(x, y, z));
        }
    }
    private static boolean owned(TileEntity value, FractionatorTile master) {
        if (!(value instanceof FractionatorTile)) return false;
        FractionatorTile tile = (FractionatorTile)value;
        return tile.configured && tile.mx == master.mx && tile.my == master.my && tile.mz == master.mz;
    }
}
