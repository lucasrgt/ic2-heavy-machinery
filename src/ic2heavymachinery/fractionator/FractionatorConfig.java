package ic2heavymachinery.fractionator;

import java.io.*;
import java.util.Properties;

/** Small explicit configuration, validated once before machine registration. */
public final class FractionatorConfig {
    public static FractionatorRecipe recipe = FractionatorRecipe.DEFAULT;
    public static int blockId = 191;
    private FractionatorConfig() {}
    public static void load(File file) {
        Properties values = new Properties();
        try {
            if (file.isFile()) try (InputStream input = new FileInputStream(file)) { values.load(input); }
            blockId = integer(values, "blockId", 191);
            if (blockId < 1 || blockId > 255) throw new IllegalArgumentException("blockId must be 1..255");
            recipe = new FractionatorRecipe(integer(values, "oilMb", 1000), integer(values, "waterMb", 100),
                integer(values, "fuelMb", 1000), integer(values, "ticks", 200), integer(values, "euPerTick", 64));
            if (!file.isFile()) {
                File parent = file.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
                try (OutputStream output = new FileOutputStream(file)) {
                    values.store(output, "IC2 Heavy Machinery: fractionator recipe and block ID");
                }
            }
        } catch (IOException error) { throw new IllegalStateException("Cannot read fractionator config " + file, error); }
    }
    private static int integer(Properties values, String key, int fallback) {
        String raw = values.getProperty(key, Integer.toString(fallback));
        values.setProperty(key, raw);
        try { return Integer.parseInt(raw.trim()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("Invalid config " + key + "=" + raw, error); }
    }
}
