package ic2heavymachinery.render;

import net.minecraft.src.*;

/** Native water simulation, converted to Retronism's grayscale range for colored liquids. */
public final class FractionatorLiquidFX extends TextureWaterFX {
    private static int overlayIndex = -1;
    private FractionatorLiquidFX(int index) { iconIndex = index; }
    public static void register() {
        if (overlayIndex < 0) overlayIndex = ModLoader.getUniqueSpriteIndex("/terrain.png");
        ModLoader.addAnimation(new FractionatorLiquidFX(overlayIndex));
    }
    public static int overlayIndex() {
        if (overlayIndex < 0) throw new IllegalStateException("Fractionator liquid texture not registered");
        return overlayIndex;
    }
    @Override public void onTick() {
        super.onTick();
        for (int pixel = 0; pixel < 256; pixel++) {
            float value = Math.max(0, Math.min(1, field_1158_g[pixel]));
            byte gray = (byte)(130 + value*value*80);
            imageData[pixel*4] = gray;
            imageData[pixel*4+1] = gray;
            imageData[pixel*4+2] = gray;
            imageData[pixel*4+3] = (byte)255;
        }
    }
}
