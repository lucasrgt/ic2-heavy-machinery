package ic2heavymachinery.integration.buildcraft;

import buildcraft.api.Orientations;
import buildcraft.core.ILiquidContainer;
import ic2heavymachinery.fractionator.*;

/** BuildCraft 2.1.1 transports only oil and has no fluid-ID argument. Never expose water or fuel here. */
public final class FractionatorOilTile extends FractionatorTile implements ILiquidContainer {
    public int fill(Orientations from, int amount) {
        return from == null ? 0 : fill(from.ordinal(), "ic2hm:crude_oil", amount, false);
    }
    public int empty(int amount, boolean doEmpty) { return 0; }
    public int getLiquidQuantity() { FractionatorTile m = master(); return m == null ? 0 : m.process.oil.amount(); }
    public int getCapacity() { FractionatorTile m = master(); return m == null ? 0 : m.process.oil.capacity; }
}
