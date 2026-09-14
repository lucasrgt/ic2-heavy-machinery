package ic2heavymachinery.integration.buildcraft;

import buildcraft.core.IMachine;
import ic2heavymachinery.fractionator.*;

/** BC's machine marker permits physical attachment without exposing its oil-only container API. */
public final class FractionatorMachineTile extends FractionatorTile implements IMachine {
    public boolean isActive() {
        FractionatorTile master=master();
        return master!=null && master.process.state()==FractionatorProcess.State.RUNNING;
    }
}
