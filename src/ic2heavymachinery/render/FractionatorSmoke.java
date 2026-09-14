package ic2heavymachinery.render;

import java.util.Random;
import ic2heavymachinery.fractionator.*;
import net.minecraft.src.*;

/** Uses the actual furnace particle implementation. Only its RGB tint changes. */
public final class FractionatorSmoke extends EntitySmokeFX {
    public FractionatorSmoke(World world, double x, double y, double z) {
        super(world,x,y,z,0,0,0);
        particleRed = .88f; particleGreen = .92f; particleBlue = .94f;
    }
    public static void emit(FractionatorTile part, Random random) {
        FractionatorTile master = part.master();
        if (master == null || master.process.state() != FractionatorProcess.State.RUNNING) return;
        // Native randomDisplayTick sampling gives the same per-outlet cadence as a lit furnace.
        if (part.lx != 4 || part.lz != 1 || part.ly != 1 && part.ly != 2) return;
        double px = 77/16.0-FractionatorLayout.INSTANCE.masterX-.5+.02;
        double pz = (part.ly==2?18:22)/16.0-FractionatorLayout.INSTANCE.masterZ-.5+random.nextFloat()*.6-.3;
        double py = master.my+(part.ly==2?34:30)/16.0-FractionatorLayout.INSTANCE.masterY+random.nextFloat()*.375-.1875;
        double x=px,z=pz;
        switch (part.facing) { case 1: x=-pz; z=px; break; case 2: x=-px; z=-pz; break; case 3: x=pz; z=-px; break; default: break; }
        ModLoader.getMinecraftInstance().effectRenderer.addEffect(new FractionatorSmoke(part.worldObj,master.mx+.5+x,py,master.mz+.5+z));
    }
}
