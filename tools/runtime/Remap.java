import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.mcphackers.rdi.injector.data.*;
import org.mcphackers.rdi.injector.transform.Transform;
import org.mcphackers.rdi.nio.*;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** Uses the pinned RetroMCP remapper; never ships game or dependency classes as mod output. */
public final class Remap {
    public static void main(String[] args) throws Exception {
        if (args.length < 5) throw new IllegalArgumentException("mappings from to output input...");
        Mappings mappings = MappingsIO.read(Paths.get(args[0]), args[1], args[2]);
        Map<String, ClassNode> all = new LinkedHashMap<>();
        for (int i = 4; i < args.length; i++) {
            Path input = Paths.get(args[i]);
            List<ClassNode> nodes = Files.isDirectory(input) ? IOUtil.readDirectory(input) : IOUtil.readJar(input);
            for (ClassNode node : nodes) all.put(node.name, node);
        }
        boolean toNamed = args[2].equals("named");
        for (String name : all.keySet()) {
            if (toNamed && name.indexOf('/') < 0 && !mappings.classes.containsKey(name))
                mappings.classes.put(name, "net/minecraft/src/" + name);
            if (!toNamed && name.startsWith("net/minecraft/src/") && !mappings.classes.containsKey(name))
                mappings.classes.put(name, name.substring("net/minecraft/src/".length()));
        }
        ClassStorage storage = new ClassStorage(new ArrayList<>(all.values()));
        Transform.stripSignatures(storage);
        RDInjector injector = new RDInjector(storage);
        injector.applyMappings(mappings).transform();
        Path output = Paths.get(args[3]);
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(output))) {
            for (ClassNode node : storage) {
                ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                node.accept(writer);
                JarEntry entry = new JarEntry(node.name + ".class");
                entry.setTime(0);
                jar.putNextEntry(entry);
                jar.write(writer.toByteArray());
                jar.closeEntry();
            }
        }
        System.out.println("Remapped " + all.size() + " classes: " + output);
    }
}
