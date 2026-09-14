package ic2heavymachinery.render;

import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.src.*;
import paulscode.sound.SoundSystem;
import ic2heavymachinery.fractionator.*;

/** Spatial loops use Minecraft's existing audio engine, so the listener and volume stay native. */
public final class FractionatorAudio {
    private static final Map<String, FractionatorTile> playing = new HashMap<String, FractionatorTile>();
    private static SoundSystem engine;
    private static World world;
    private static final float VOLUME = .06f;
    private static final int RANGE = 12;
    private FractionatorAudio() {}
    public static void tick(Minecraft client) {
        SoundSystem current = engine();
        if (current != engine || client.theWorld != world) { stop(); engine = current; world = client.theWorld; }
        if (engine == null || world == null || client.gameSettings.soundVolume <= 0) { stop(); return; }
        Set<String> desired = new HashSet<String>();
        for (Object value : world.loadedTileEntityList) {
            if (!(value instanceof FractionatorTile)) continue;
            FractionatorTile tile = (FractionatorTile)value;
            if (!tile.isMaster() || tile.dismantling || tile.func_31006_g() || tile.process.state() != FractionatorProcess.State.RUNNING) continue;
            if (client.thePlayer == null || tile.getDistanceFrom(client.thePlayer.posX,client.thePlayer.posY,client.thePlayer.posZ) > RANGE*RANGE) continue;
            String id = "ic2hm-fractionator-"+tile.xCoord+"-"+tile.yCoord+"-"+tile.zCoord;
            desired.add(id);
            if (!playing.containsKey(id)) {
                engine.newSource(false,id,FractionatorAudio.class.getResource("/fractionator/process.wav"),"ic2hm-process.wav",true,
                    tile.xCoord+.5f,tile.yCoord+1f,tile.zCoord+.5f,2,RANGE);
                playing.put(id,tile);
                engine.setVolume(id,VOLUME*client.gameSettings.soundVolume);
                engine.play(id);
            } else engine.setVolume(id,VOLUME*client.gameSettings.soundVolume);
        }
        for (String id : new ArrayList<String>(playing.keySet())) if (!desired.contains(id)) {
            engine.stop(id); engine.removeSource(id); playing.remove(id);
        }
    }
    public static void stop() {
        if (engine != null) for (String id : playing.keySet()) { engine.stop(id); engine.removeSource(id); }
        playing.clear();
    }
    public static int activeSources() { return playing.size(); }
    private static SoundSystem engine() {
        try {
            // The game exposes no sound-engine getter; matching the public type survives named/obfuscated runtimes.
            for (Field field : SoundManager.class.getDeclaredFields()) if (field.getType() == SoundSystem.class) {
                field.setAccessible(true); return (SoundSystem)field.get(null);
            }
            throw new IllegalStateException("Minecraft sound engine field unavailable");
        } catch (IllegalAccessException error) { throw new IllegalStateException("Cannot access Minecraft audio engine",error); }
    }
}
