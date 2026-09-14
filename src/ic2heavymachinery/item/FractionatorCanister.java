package ic2heavymachinery.item;

import forge.ITextureProvider;
import net.minecraft.src.*;

public final class FractionatorCanister extends Item implements ITextureProvider {
    private final String texture;
    public FractionatorCanister(int id, String name, Item reference) {
        super(id-256);
        texture = ((ITextureProvider)reference).getTextureFile();
        setItemName(name); setIconIndex(reference.getIconFromDamage(0)); maxStackSize = 1; setHasSubtypes(true); setMaxDamage(0);
    }
    public String getTextureFile() { return texture; }
    @Override public String getItemNameIS(ItemStack stack) {
        return getItemName();
    }
}
