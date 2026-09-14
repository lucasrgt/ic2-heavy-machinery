package ic2heavymachinery.fractionator;

/** A permanently typed tank. Simulation and rejection never mutate its contents. */
public final class FluidTank {
    public final String fluid;
    public final int capacity;
    private int amount;

    public FluidTank(String fluid, int capacity) {
        if (fluid == null || fluid.length() == 0 || capacity <= 0) throw new IllegalArgumentException("tank");
        this.fluid = fluid;
        this.capacity = capacity;
    }

    public int amount() { return amount; }
    public int space() { return capacity - amount; }
    public int fill(String type, int quantity, boolean simulate) {
        if (!fluid.equals(type) || quantity <= 0) return 0;
        int accepted = Math.min(quantity, space());
        if (!simulate) amount += accepted;
        return accepted;
    }
    public int drain(String type, int quantity, boolean simulate) {
        if (!fluid.equals(type) || quantity <= 0) return 0;
        int removed = Math.min(quantity, amount);
        if (!simulate) amount -= removed;
        return removed;
    }
    public void restore(int value) {
        if (value < 0 || value > capacity) throw new IllegalArgumentException("Invalid " + fluid + " amount: " + value);
        amount = value;
    }
}
