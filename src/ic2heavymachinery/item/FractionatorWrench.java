package ic2heavymachinery.item;

import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.IC2HM_IC2Ref;
import forge.ITextureProvider;
import net.minecraft.src.*;

/** Right-click the gold controller face to form; sneak-right-click any part to restore construction. */
public final class FractionatorWrench extends Item implements ITextureProvider {
    public static final int ID = 624;
    public FractionatorWrench() { super(ID-256); maxStackSize = 1; setIconIndex(IC2HM_IC2Ref.itemToolWrench.getIconFromDamage(0)); setItemName("ic2hm.assemblyWrench"); }
    public String getTextureFile() { return ((ITextureProvider)IC2HM_IC2Ref.itemToolWrench).getTextureFile(); }
    @Override public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int face) {
        if (world.multiplayerWorld) return false;
        TileEntity value = world.getBlockTileEntity(x, y, z);
        if (value instanceof FractionatorTile) {
            FractionatorTile part = (FractionatorTile)value;
            if (part.master() == null) return false;
            if (player.isSneaking()) FractionatorStructure.dismantle(part, Integer.MIN_VALUE, -1, Integer.MIN_VALUE);
            else player.addChatMessage("Sneak + right-click to dismantle and recover tanks.");
            return true;
        }
        for (int direction = 0; direction < 4; direction++) if (FractionatorLayout.side(3, direction) == face) {
            boolean formed = FractionatorStructure.form(world, x, y, z, direction);
            player.addChatMessage(formed ? "Fractionator formed (5 x 4 x 3)." : "Structure mismatch: check materials, air cells and clearance.");
            return formed;
        }
        return false;
    }
}
