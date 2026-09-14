package ic2heavymachinery.fractionator;

/** Immutable recipe snapshot; an in-flight batch keeps its recipe across config changes. */
public final class FractionatorRecipe {
    public static final FractionatorRecipe DEFAULT = new FractionatorRecipe(1000, 100, 1000, 200, 64);
    public final int oil, water, fuel, ticks, eu;

    public FractionatorRecipe(int oil, int water, int fuel, int ticks, int eu) {
        if (oil <= 0 || oil > 16000 || water <= 0 || water > 16000 || fuel <= 0 || fuel > 16000
                || ticks <= 0 || ticks > 1200000 || eu <= 0 || eu > 512)
            throw new IllegalArgumentException("Recipe must fit 16000 mB tanks, 1..1200000 ticks and 1..512 EU/t");
        this.oil = oil; this.water = water; this.fuel = fuel; this.ticks = ticks; this.eu = eu;
    }
}
