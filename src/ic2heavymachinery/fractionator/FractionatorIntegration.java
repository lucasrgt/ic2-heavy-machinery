package ic2heavymachinery.fractionator;

/** Optional classes are resolved only after BuildCraft is detected. The base mod has no BC linkage. */
public final class FractionatorIntegration {
    public static boolean buildCraft;
    private FractionatorIntegration() {}
    public static void detect() {
        try { Class.forName("buildcraft.core.ILiquidContainer", false, FractionatorIntegration.class.getClassLoader()); buildCraft = true; }
        catch (ClassNotFoundException absent) { buildCraft = false; }
    }
    public static FractionatorTile createTile(FractionatorLayout.Port port) {
        if (port != null && port.id.equals("energy")) return new FractionatorEnergyTile();
        if (buildCraft && port != null && port.id.startsWith("oil_"))
            return (FractionatorTile)instance("ic2heavymachinery.integration.buildcraft.FractionatorOilTile");
        if (buildCraft && port != null && (port.id.equals("water") || port.id.equals("fuel")))
            return (FractionatorTile)instance("ic2heavymachinery.integration.buildcraft.FractionatorMachineTile");
        return new FractionatorTile();
    }
    public static Object instance(String name) {
        try { return Class.forName(name).newInstance(); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot load optional integration " + name, error); }
    }
}
