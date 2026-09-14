package ic2heavymachinery.fractionator;

import java.io.*;
import java.util.*;

/** Data authored through Aero Machine Maker and Pixel Harness, never a handwritten structure array. */
public final class FractionatorLayout {
    public static final FractionatorLayout INSTANCE = new FractionatorLayout();
    public final int width, height, depth, masterX, masterY, masterZ;
    private final int[] originals;
    public final List<Port> ports;
    public static final class Port {
        public final String id;
        public final int x, y, z, face;
        Port(DataInputStream in) throws IOException {
            id = in.readUTF(); x = in.readInt(); y = in.readInt(); z = in.readInt(); face = in.readInt();
        }
    }
    private FractionatorLayout() {
        try (DataInputStream in = new DataInputStream(FractionatorLayout.class.getResourceAsStream("/fractionator/structure.bin"))) {
            if (in.readInt() != 0x49463231) throw new IOException("Invalid fractionator structure");
            width = in.readInt(); height = in.readInt(); depth = in.readInt();
            masterX = in.readInt(); masterY = in.readInt(); masterZ = in.readInt();
            if (width != 5 || height != 4 || depth != 3) throw new IOException("Unexpected dimensions");
            originals = new int[width * height * depth];
            for (int i = 0; i < originals.length; i++) originals[i] = in.readInt();
            int count = in.readInt();
            if (count < 1 || count > originals.length) throw new IOException("Invalid port count");
            List<Port> data = new ArrayList<Port>();
            for (int i = 0; i < count; i++) data.add(new Port(in));
            ports = Collections.unmodifiableList(data);
            if (in.read() != -1) throw new IOException("Trailing structure data");
        } catch (IOException error) { throw new IllegalStateException("Cannot load authored structure", error); }
    }
    public int original(int x, int y, int z) { return originals[y * width * depth + z * width + x]; }
    public Port port(int x, int y, int z) {
        for (Port p : ports) if (p.x == x && p.y == y && p.z == z) return p;
        return null;
    }
    public Port port(String id) {
        for (Port p : ports) if (p.id.equals(id)) return p;
        throw new IllegalArgumentException("Unknown port " + id);
    }
    public static int dx(int x, int z, int facing) {
        switch (facing & 3) { case 1: return -z; case 2: return -x; case 3: return z; default: return x; }
    }
    public static int dz(int x, int z, int facing) {
        switch (facing & 3) { case 1: return x; case 2: return -z; case 3: return -x; default: return z; }
    }
    public static int side(int local, int facing) {
        int[] ring = {3, 4, 2, 5};
        if (local < 2) return local;
        for (int i = 0; i < 4; i++) if (ring[i] == local) return ring[(i + facing) & 3];
        return -1;
    }
}
