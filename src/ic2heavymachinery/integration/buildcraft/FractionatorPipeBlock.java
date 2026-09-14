package ic2heavymachinery.integration.buildcraft;

import buildcraft.api.IPipeConnection;
import ic2heavymachinery.block.FractionatorBlock;
import ic2heavymachinery.fractionator.*;
import net.minecraft.src.*;

/** Physical pipe attachment is independent from typed fluid acceptance. */
public final class FractionatorPipeBlock extends FractionatorBlock implements IPipeConnection {
    public boolean isPipeConnected(IBlockAccess world, int x, int y, int z, int px, int py, int pz) {
        TileEntity value = world.getBlockTileEntity(x,y,z);
        if (!(value instanceof FractionatorTile)) return false;
        FractionatorTile tile = (FractionatorTile)value;
        FractionatorLayout.Port port = tile.port();
        if (port == null || !(port.id.startsWith("oil_") || port.id.equals("water") || port.id.equals("fuel"))) return false;
        int side = FractionatorLayout.side(port.face,tile.facing);
        return py == y && px == x+(side==4?-1:side==5?1:0) && pz == z+(side==2?-1:side==3?1:0);
    }
}
