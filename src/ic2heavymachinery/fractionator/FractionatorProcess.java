package ic2heavymachinery.fractionator;

/** Server-owned deterministic process, shared by the real tile and the acceptance suite. */
public final class FractionatorProcess {
    public enum State { UNFORMED, REDSTONE_OFF, INPUT_MISSING, OUTPUT_FULL, NO_ENERGY, RUNNING }
    public static final int ENERGY_CAPACITY = 64000;
    public final FluidTank oil = new FluidTank("ic2hm:crude_oil", 16000);
    public final FluidTank water = new FluidTank("minecraft:water", 16000);
    public final FluidTank fuel = new FluidTank("ic2hm:fuel", 16000);
    private int energy, progress;
    private long batches;
    private FractionatorRecipe batch;
    private State state = State.UNFORMED;

    public int energy() { return energy; }
    public int progress() { return progress; }
    public long batches() { return batches; }
    public State state() { return state; }
    public FractionatorRecipe batch() { return batch; }
    public int demand() { return ENERGY_CAPACITY - energy; }
    /** Returns unused EU; oversized packets are rejected whole. */
    public int inject(int packet) {
        if (packet <= 0) return packet;
        if (packet > 512) return packet;
        int accepted = Math.min(packet, demand());
        energy += accepted;
        return packet - accepted;
    }
    public void tick(boolean formed, boolean powered, FractionatorRecipe configured) {
        FractionatorRecipe recipe = batch == null ? configured : batch;
        if (!formed) { state = State.UNFORMED; return; }
        if (!powered) { state = State.REDSTONE_OFF; return; }
        if (oil.amount() < recipe.oil || water.amount() < recipe.water) { state = State.INPUT_MISSING; return; }
        if (fuel.space() < recipe.fuel) { state = State.OUTPUT_FULL; return; }
        if (energy < recipe.eu) { state = State.NO_ENERGY; return; }
        state = State.RUNNING;
        batch = recipe;
        energy -= recipe.eu;
        if (++progress < recipe.ticks) return;
        oil.drain(oil.fluid, recipe.oil, false);
        water.drain(water.fluid, recipe.water, false);
        fuel.fill(fuel.fluid, recipe.fuel, false);
        batches++;
        progress = 0;
        batch = null;
    }
    public void restore(int eu, int ticks, long completed, FractionatorRecipe recipe) {
        if (eu < 0 || eu > ENERGY_CAPACITY || ticks < 0 || completed < 0
                || (ticks > 0 && (recipe == null || ticks >= recipe.ticks)))
            throw new IllegalArgumentException("Invalid persisted fractionator process");
        energy = eu; progress = ticks; batches = completed; batch = ticks == 0 ? null : recipe;
        state = State.UNFORMED;
    }
}
