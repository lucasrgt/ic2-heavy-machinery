package ic2heavymachinery.api;

/** Public optional integration API. Face uses vanilla 0..5; quantities are integer mB.
 * A committed call returns exactly the quantity transferred. Simulations never mutate.
 * Fluid identity is required even when a destination is empty. */
public interface IC2HM_FluidPort {
    int fill(int side, String fluid, int amount, boolean simulate);
    int drain(int side, String fluid, int amount, boolean simulate);
    String fluid(int side);
    int amount(int side);
    int capacity(int side);
}
