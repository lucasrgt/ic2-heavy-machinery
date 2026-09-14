import ic2heavymachinery.fractionator.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class FractionatorProcessTest {
    private FractionatorProcess ready() {
        FractionatorProcess p = new FractionatorProcess();
        p.oil.fill(p.oil.fluid, 1000, false); p.water.fill(p.water.fluid, 100, false);
        for (int i = 0; i < 25; i++) assertEquals(0,p.inject(512));
        return p;
    }
    @Test public void exactRecipeConservesInputsUntilCommit() {
        FractionatorProcess p = ready();
        for (int i = 0; i < 199; i++) p.tick(true,true,FractionatorRecipe.DEFAULT);
        assertEquals(1000,p.oil.amount()); assertEquals(100,p.water.amount()); assertEquals(0,p.fuel.amount());
        assertEquals(64,p.energy()); assertEquals(199,p.progress());
        p.tick(true,true,FractionatorRecipe.DEFAULT);
        assertEquals(0,p.oil.amount()); assertEquals(0,p.water.amount()); assertEquals(1000,p.fuel.amount());
        assertEquals(0,p.energy()); assertEquals(0,p.progress()); assertEquals(1,p.batches());
    }
    @Test public void allPauseReasonsPreserveClockAndEnergy() {
        FractionatorProcess p = ready(); p.tick(true,true,FractionatorRecipe.DEFAULT);
        int energy = p.energy();
        p.tick(false,true,FractionatorRecipe.DEFAULT); assertEquals(FractionatorProcess.State.UNFORMED,p.state());
        p.tick(true,false,FractionatorRecipe.DEFAULT); assertEquals(FractionatorProcess.State.REDSTONE_OFF,p.state());
        p.water.restore(0); p.tick(true,true,FractionatorRecipe.DEFAULT); assertEquals(FractionatorProcess.State.INPUT_MISSING,p.state());
        p.water.restore(100); p.fuel.restore(15001); p.tick(true,true,FractionatorRecipe.DEFAULT);
        assertEquals(FractionatorProcess.State.OUTPUT_FULL,p.state());
        assertEquals(1,p.progress()); assertEquals(energy,p.energy()); assertEquals(1000,p.oil.amount());
        p.fuel.restore(0); p.restore(0,1,0,p.batch()); p.tick(true,true,FractionatorRecipe.DEFAULT);
        assertEquals(FractionatorProcess.State.NO_ENERGY,p.state()); assertEquals(1,p.progress());
    }
    @Test public void exactlyEnoughOutputSpacePermitsCompletion() {
        FractionatorProcess p = ready(); p.fuel.restore(15000);
        for (int i = 0; i < 200; i++) p.tick(true,true,FractionatorRecipe.DEFAULT);
        assertEquals(16000,p.fuel.amount()); assertEquals(1,p.batches());
    }
    @Test public void wrongFluidRejectedEvenWhenEmptyAndSimulationIsPure() {
        FluidTank tank = new FluidTank("water",16000);
        assertEquals(0,tank.fill("oil",1000,false)); assertEquals(0,tank.amount());
        assertEquals(16000,tank.fill("water",Integer.MAX_VALUE,true)); assertEquals(0,tank.amount());
        assertEquals(16000,tank.fill("water",Integer.MAX_VALUE,false));
        assertEquals(0,tank.fill("water",1,false)); assertEquals(0,tank.drain("oil",500,false));
        assertEquals(16000,tank.drain("water",Integer.MAX_VALUE,true)); assertEquals(16000,tank.amount());
        assertEquals(16000,tank.drain("water",Integer.MAX_VALUE,false)); assertEquals(0,tank.amount());
        assertEquals(0,tank.fill("water",-1,false)); assertEquals(0,tank.drain("water",-1,false));
    }
    @Test public void energyPacketsHaveExactRemaindersAndHvLimit() {
        FractionatorProcess p = new FractionatorProcess();
        assertEquals(513,p.inject(513)); assertEquals(Integer.MAX_VALUE,p.inject(Integer.MAX_VALUE));
        assertEquals(0,p.energy());
        for (int i = 0; i < 124; i++) assertEquals(0,p.inject(512));
        assertEquals(0,p.inject(500)); assertEquals(488,p.inject(500));
        assertEquals(64000,p.energy()); assertEquals(512,p.inject(512));
    }
    @Test public void runningBatchRetainsRecipeAfterConfigChangeAndReload() {
        FractionatorProcess p = ready(); p.tick(true,true,FractionatorRecipe.DEFAULT);
        FractionatorRecipe changed = new FractionatorRecipe(500,50,500,20,32);
        FractionatorProcess loaded = new FractionatorProcess();
        loaded.oil.restore(p.oil.amount()); loaded.water.restore(p.water.amount());
        loaded.restore(p.energy(),p.progress(),p.batches(),p.batch());
        for (int i = 0; i < 199; i++) loaded.tick(true,true,changed);
        assertEquals(1000,loaded.fuel.amount()); assertEquals(0,loaded.oil.amount()); assertEquals(0,loaded.energy());
        loaded.oil.restore(500); loaded.water.restore(50); loaded.inject(512); loaded.inject(128);
        for (int i = 0; i < 20; i++) loaded.tick(true,true,changed);
        assertEquals(1500,loaded.fuel.amount()); assertEquals(2,loaded.batches());
    }
    @Test public void randomizedTankTransfersConserveEveryMillibucket() {
        java.util.Random random = new java.util.Random(173);
        FluidTank tank = new FluidTank("fuel",16000); long supplied=0,removed=0;
        for (int i = 0; i < 10000; i++) {
            int offer = random.nextInt(50000);
            if (random.nextBoolean()) supplied += tank.fill("fuel",offer,false);
            else removed += tank.drain("fuel",offer,false);
            assertEquals(supplied-removed,tank.amount()); assertTrue(tank.amount()>=0 && tank.amount()<=16000);
        }
    }
    @Test public void corruptPersistenceAndInvalidRecipesFailClosed() {
        assertThrows(IllegalArgumentException.class,()->new FractionatorRecipe(0,100,1000,200,64));
        assertThrows(IllegalArgumentException.class,()->new FractionatorRecipe(1000,100,16001,200,64));
        assertThrows(IllegalArgumentException.class,()->new FractionatorRecipe(1000,100,1000,0,64));
        assertThrows(IllegalArgumentException.class,()->new FractionatorRecipe(1000,100,1000,200,513));
        FractionatorProcess p = new FractionatorProcess();
        assertThrows(IllegalArgumentException.class,()->p.oil.restore(-1));
        assertThrows(IllegalArgumentException.class,()->p.restore(64001,0,0,null));
        assertThrows(IllegalArgumentException.class,()->p.restore(0,200,0,FractionatorRecipe.DEFAULT));
        assertThrows(IllegalArgumentException.class,()->p.restore(0,1,0,null));
    }
}
