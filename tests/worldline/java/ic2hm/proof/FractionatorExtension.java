package ic2hm.proof;

import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import worldline.extension.*;

/** Evidence must be emitted by assertions executing in the official game process. */
public final class FractionatorExtension implements WorldlineExtension {
    @Override public void register(WorldlineExtensionRegistry registry) {
        registry.subject(ExtensionSubject.of("ic2hm:fractionator",ExtensionSubjectKind.SUBSYSTEM,"5x4x3 IC2 fractionator"));
        registry.fixture("fresh-game",context -> {
            if(!context.runtime().getClass().getName().startsWith("worldline.modloader.testkit."))
                throw new AssertionError("Requires the qualified real legacy client provider");
        });
        registry.action("exercise-machine",context -> {
            Path root=Paths.get(System.getenv("IC2HM_PROOF_ROOT")), evidence=root.resolve("runtime.properties");
            for(int tick=0;tick<1200;tick++) {
                context.tick();
                if(!Files.isRegularFile(evidence)) continue;
                Properties values=read(evidence);
                if("FAILED".equals(values.getProperty("status"))) throw new AssertionError(values.getProperty("detail"));
                if(!"PASS".equals(values.getProperty("status"))) continue;
                context.attach("minecraft-runtime.properties",Files.readAllBytes(evidence));
                if(Files.isDirectory(root.resolve("screenshots"))) try(java.util.stream.Stream<Path> images=Files.list(root.resolve("screenshots"))) {
                    for(Path path:(Iterable<Path>)images::iterator) context.attach(path.getFileName().toString(),Files.readAllBytes(path));
                }
                return;
            }
            throw new AssertionError("Fixture did not finish within 1200 controlled ticks");
        });
        registry.observation("pipeline",context -> read(Paths.get(System.getenv("IC2HM_PROOF_ROOT"),"runtime.properties")).getProperty("status"));
        registry.oracle("equatable",ExtensionOracles.equatable());
        registry.contract(ExtensionContract.builder("real-machine-pipeline","ic2hm:fractionator")
            .fixture("fresh-game").action("exercise-machine").observation("pipeline").oracle("equatable")
            .mode(ExtensionMode.CUSTOM_CONTRACT).custom(ExtensionEvidence.signature(Collections.singletonMap("pipeline","PASS"))).build());
    }
    private static Properties read(Path path) throws Exception {
        Properties values=new Properties(); try(InputStream input=Files.newInputStream(path)) { values.load(input); } return values;
    }
}
