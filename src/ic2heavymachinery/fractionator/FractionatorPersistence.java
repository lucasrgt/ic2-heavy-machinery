package ic2heavymachinery.fractionator;

import net.minecraft.src.NBTTagCompound;

/** Versioned persistence rejects corrupt state rather than silently duplicating or deleting fluid. */
public final class FractionatorPersistence {
    private FractionatorPersistence() {}
    public static void write(FractionatorProcess p, NBTTagCompound tag) {
        tag.setInteger("ProcessVersion", 1);
        tag.setInteger("Oil", p.oil.amount()); tag.setInteger("Water", p.water.amount()); tag.setInteger("Fuel", p.fuel.amount());
        tag.setInteger("Energy", p.energy()); tag.setInteger("Progress", p.progress()); tag.setLong("Batches", p.batches());
        if (p.batch() != null) {
            FractionatorRecipe r = p.batch();
            tag.setInteger("RecipeOil", r.oil); tag.setInteger("RecipeWater", r.water); tag.setInteger("RecipeFuel", r.fuel);
            tag.setInteger("RecipeTicks", r.ticks); tag.setInteger("RecipeEU", r.eu);
        }
    }
    public static void read(FractionatorProcess p, NBTTagCompound tag) {
        if (tag.getInteger("ProcessVersion") != 1) throw new IllegalArgumentException("Unsupported fractionator process version");
        FractionatorRecipe recipe = null;
        if (tag.getInteger("Progress") > 0) recipe = new FractionatorRecipe(tag.getInteger("RecipeOil"),
            tag.getInteger("RecipeWater"), tag.getInteger("RecipeFuel"), tag.getInteger("RecipeTicks"), tag.getInteger("RecipeEU"));
        p.oil.restore(tag.getInteger("Oil")); p.water.restore(tag.getInteger("Water")); p.fuel.restore(tag.getInteger("Fuel"));
        p.restore(tag.getInteger("Energy"), tag.getInteger("Progress"), tag.getLong("Batches"), recipe);
    }
}
