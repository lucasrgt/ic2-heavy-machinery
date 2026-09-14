package net.minecraft.src;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import aero.modellib.model.*;
import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.render.*;
import ic2heavymachinery.container.FractionatorContainer;

/** Assertions execute against actual GL textures/lists, native particles, sound engine and player slots. */
public final class IC2HMVisualFixture {
    private IC2HMVisualFixture() {}
    public static void capture(Minecraft client,File root,String name) throws Exception {
        File directory=new File(root,"screenshots"); directory.mkdirs();
        Set<String> previous=new HashSet<String>(Arrays.asList(directory.list()));
        ScreenShotHelper.saveScreenshot(root,client.displayWidth,client.displayHeight);
        for(File file:directory.listFiles()) if(!previous.contains(file.getName())) {
            Files.move(file.toPath(),new File(directory,name+".png").toPath()); return;
        }
        throw new AssertionError("Native screenshot was not written");
    }
    public static void models() {
        int models=0,drawn=0,triangles=0;
        for(int cell=0;cell<60;cell++) for(int texture=0;texture<7;texture++) {
            if((FractionatorGeometry.mask(cell)&1<<texture)==0) continue;
            Aero_MeshModel model=Aero_ObjLoader.load("/fractionator/cell-"+cell+"-"+texture+".obj");
            models++; triangles+=model.triangleCount();
            int[] lists=model.getAtRestListIds();
            if(lists==null) continue;
            for(int id:lists) if(id!=0) { IC2HMFixture.check(GL11.glIsList(id),"native Aero GL list exists"); drawn++; }
        }
        IC2HMFixture.check(models==117 && triangles==7310 && drawn>0,"complete model parsed and drawn by AeroModelLib");
        System.out.println("IC2HM_AERO models="+models+" triangles="+triangles+" drawn-lists="+drawn);
    }
    public static void textures(Minecraft client) {
        for(int state=0;state<2;state++) {
            Set<Integer> fuel=new HashSet<Integer>(),water=new HashSet<Integer>();
            for(int level=0;level<=10;level++) fuel.add(texture(client,"texture-2-"+state+"-"+level+"-0"));
            for(int level=0;level<=3;level++) water.add(texture(client,"texture-0-"+state+"-"+level+"-0"));
            IC2HMFixture.check(fuel.size()==11 && water.size()==4,"actual GL gauge textures distinguish every authored level");
        }
        Set<Integer> phases=new HashSet<Integer>();
        for(int phase=0;phase<4;phase++) phases.add(texture(client,"texture-2-1-5-"+phase));
        IC2HMFixture.check(phases.size()==4,"four flowing fluid animation frames uploaded to GL");
        IC2HMFixture.check(texture(client,"texture-0-0-3-0")!=texture(client,"texture-0-1-3-0"),"heater active/idle pixels differ");
        IC2HMFixture.check(texture(client,"texture-2-0-5-0")!=texture(client,"texture-2-1-5-0"),"controller LED active/idle pixels differ");
        IC2HMFixture.check(texture(client,"emission-0-1")!=texture(client,"emission-0-0"),"heater emission mask switches");
    }
    private static int texture(Minecraft client,String name) {
        int id=client.renderEngine.getTexture("/fractionator/"+name+".png"); client.renderEngine.bindTexture(id);
        int w=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_WIDTH),h=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_HEIGHT);
        IC2HMFixture.check(w>0 && h>0,"texture uploaded "+name);
        ByteBuffer pixels=BufferUtils.createByteBuffer(w*h*4);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
        int hash=1; for(int i=0;i<pixels.capacity();i++) hash=31*hash+(pixels.get(i)&255);
        return hash;
    }
    public static void smoke(Minecraft client,IC2HMFixture f,boolean running) throws Exception {
        List[] layers=null;
        for(Field field:EffectRenderer.class.getDeclaredFields()) if(field.getType().isArray() && List.class.isAssignableFrom(field.getType().getComponentType())) {
            field.setAccessible(true); layers=(List[])field.get(client.effectRenderer);
        }
        IC2HMFixture.check(layers!=null,"native particle layer access");
        int before=smokeCount(layers);
        for(int y=0;y<4;y++) for(int z=0;z<3;z++) for(int x=0;x<5;x++)
            FractionatorRegistration.block.randomDisplayTick(f.world,f.x(x,z),f.y(y),f.z(x,z),new Random(173));
        int after=smokeCount(layers);
        IC2HMFixture.check(after-before==(running?2:0),"smoke emits only at two authored outlets while running");
        for(List layer:layers) for(Object value:layer) if(value instanceof FractionatorSmoke) {
            EntityFX particle=(EntityFX)value;
            IC2HMFixture.check(particle instanceof EntitySmokeFX && particle.particleRed==.88f && particle.particleGreen==.92f
                && particle.particleBlue==.94f && particle.getFXLayer()==0,"native furnace particle, gray-white tint and vanilla sprite layer");
        }
    }
    private static int smokeCount(List[] layers) {
        int count=0; for(List layer:layers) for(Object value:layer) if(value instanceof FractionatorSmoke) count++; return count;
    }
    public static void audio(Minecraft client,boolean running) {
        FractionatorAudio.tick(client);
        IC2HMFixture.check(FractionatorAudio.activeSources()==(running?1:0),"one native spatial sound per active machine");
        if(!running) return;
        float volume=client.gameSettings.soundVolume; client.gameSettings.soundVolume=0;
        FractionatorAudio.tick(client); IC2HMFixture.check(FractionatorAudio.activeSources()==0,"mute removes loop");
        client.gameSettings.soundVolume=volume; FractionatorAudio.tick(client);
        IC2HMFixture.check(FractionatorAudio.activeSources()==1,"unmute restores one loop");
    }
    public static void inventory(Minecraft client,FractionatorTile master) {
        FractionatorContainer container=new FractionatorContainer(client.thePlayer.inventory,master);
        IC2HMFixture.check(container.slots.size()==36,"36 actual player inventory slots");
        Slot main=(Slot)container.slots.get(0),hotbar=(Slot)container.slots.get(27);
        IC2HMFixture.check(main.xDisplayPosition==8 && main.yDisplayPosition==84 && hotbar.yDisplayPosition==142,"authored native slot coordinates");
        main.putStack(new ItemStack(Item.ingotIron,12));
        IC2HMFixture.check(client.thePlayer.inventory.getStackInSlot(9).stackSize==12,"GUI slot writes actual player inventory");
        container.getStackInSlot(0);
        IC2HMFixture.check(client.thePlayer.inventory.getStackInSlot(9)==null && client.thePlayer.inventory.getStackInSlot(0).stackSize==12,"shift-click main to hotbar");
        container.getStackInSlot(27);
        IC2HMFixture.check(client.thePlayer.inventory.getStackInSlot(0)==null && client.thePlayer.inventory.getStackInSlot(9).stackSize==12,"shift-click hotbar to main");
    }
}
