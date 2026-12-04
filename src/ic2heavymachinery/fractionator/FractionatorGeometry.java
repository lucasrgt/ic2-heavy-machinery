package ic2heavymachinery.fractionator;

import java.io.*;

/** Authored model faces and collision geometry share the same cell coordinate system. */
public final class FractionatorGeometry {
    private static final float[][][][] BOXES = new float[4][60][][];
    private static final int[] MASKS = new int[60];
    static {
        try (DataInputStream in = new DataInputStream(FractionatorGeometry.class.getResourceAsStream("/fractionator/geometry.bin"))) {
            if (in.readInt() != 0x49463247) throw new IOException("Invalid geometry header");
            for (int cell = 0; cell < 60; cell++) {
                MASKS[cell] = in.readInt();
                int count = in.readInt();
                if (count < 0 || count > 4096) throw new IOException("Invalid collision count");
                for (int f = 0; f < 4; f++) BOXES[f][cell] = new float[count][6];
                for (int box = 0; box < count; box++) {
                    for (int i = 0; i < 6; i++) {
                        float value = in.readFloat();
                        if (Float.isNaN(value) || value < 0 || value > 1) throw new IOException("Invalid collision coordinate");
                        BOXES[0][cell][box][i] = value;
                    }
                    for (int f = 1; f < 4; f++) {
                        float[] a = BOXES[f-1][cell][box], b = BOXES[f][cell][box];
                        b[0] = 1-a[5]; b[1] = a[1]; b[2] = a[0]; b[3] = 1-a[2]; b[4] = a[4]; b[5] = a[3];
                    }
                }
            }
            if (in.read() != -1) throw new IOException("Trailing geometry data");
        } catch (IOException error) { throw new IllegalStateException("Cannot load fractionator geometry", error); }
    }
    private FractionatorGeometry() {}
    public static int cell(FractionatorTile tile) { return tile.ly*15 + tile.lz*5 + tile.lx; }
    public static int mask(int cell) { return MASKS[cell]; }
    public static float[][] boxes(FractionatorTile tile) { return BOXES[tile.facing][cell(tile)]; }
}
