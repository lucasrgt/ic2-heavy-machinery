package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.*;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.render.*;

/** Compare actual GUI framebuffer pixels against the current native terrain animation. */
public final class IC2HMLiquidVisualFixture {
    private IC2HMLiquidVisualFixture() {}
    public static void verify(Minecraft client, FractionatorTile master) throws Exception {
        client.renderEngine.bindTexture(client.renderEngine.getTexture("/terrain.png"));
        int width=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_WIDTH);
        int height=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_HEIGHT);
        IC2HMFixture.check(width==256 && height==256,"native 16px terrain atlas");
        ByteBuffer atlas=BufferUtils.createByteBuffer(width*height*4);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,atlas);
        int overlay=FractionatorLiquidFX.overlayIndex();
        Set<Integer> shades=new HashSet<Integer>();
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int at=offset(overlay,x,y,width),gray=atlas.get(at)&255;
            IC2HMFixture.check(gray>=130 && gray<=210 && gray==(atlas.get(at+1)&255)
                && gray==(atlas.get(at+2)&255) && (atlas.get(at+3)&255)==255,"Retronism grayscale animation on actual terrain texture");
            shades.add(gray);
        }
        IC2HMFixture.check(shades.size()>1,"liquid overlay contains live water detail");
        ScaledResolution scaled=new ScaledResolution(client.gameSettings,client.displayWidth,client.displayHeight);
        int left=(scaled.getScaledWidth()-176)/2,top=(scaled.getScaledHeight()-166)/2;
        BufferedImage ticks=ImageIO.read(IC2HMLiquidVisualFixture.class.getResourceAsStream("/fractionator/gui-tank-overlay.png"));
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPushMatrix();
        try {
            client.entityRenderer.func_905_b();
            GL11.glDisable(GL11.GL_LIGHTING); GL11.glDisable(GL11.GL_DEPTH_TEST);
            client.currentScreen.drawScreen(-100,-100,0);
            ByteBuffer screen=BufferUtils.createByteBuffer(client.displayWidth*client.displayHeight*4);
            GL11.glReadPixels(0,0,client.displayWidth,client.displayHeight,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,screen);
            checkTank(client,screen,atlas,ticks,scaled.scaleFactor,left,top,52,master.process.water,Block.waterMoving.blockIndexInTexture,0xffffff);
            checkTank(client,screen,atlas,ticks,scaled.scaleFactor,left,top,78,master.process.oil,overlay,0x8c5928);
            checkTank(client,screen,atlas,ticks,scaled.scaleFactor,left,top,139,master.process.fuel,overlay,0xffc64b);
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPopAttrib();
        }
        Set<Integer> phases=new HashSet<Integer>();
        for(int tick=0;tick<64;tick++) phases.add(FractionatorRenderer.flowPhase(tick));
        IC2HMFixture.check(phases.size()==4 && FractionatorRenderer.flowPhase(0)==FractionatorRenderer.flowPhase(15)
            && FractionatorRenderer.flowPhase(16)!=FractionatorRenderer.flowPhase(15),"model reservoirs hold frames for 16 ticks, a 64-tick cycle");
    }
    private static int offset(int icon,int x,int y,int width) { return (((icon>>4)*16+y)*width+(icon&15)*16+x)*4; }
    private static void checkTank(Minecraft client,ByteBuffer screen,ByteBuffer atlas,BufferedImage ticks,int scale,
            int left,int top,int gx,FluidTank tank,int icon,int tint) {
        int filled=tank.amount()==0?0:Math.max(1,tank.amount()*42/tank.capacity),start=42-filled;
        for(int row=0;row<42;row++) for(int col=0;col<16;col++) {
            if((ticks.getRGB(gx+col,22+row)>>>24)!=0) continue;
            int x=(left+gx+col)*scale+scale/2,y=client.displayHeight-1-((top+22+row)*scale+scale/2);
            int pixel=(y*client.displayWidth+x)*4;
            for(int channel=0;channel<3;channel++) {
                int expected=139;
                if(row>=start) {
                    int source=atlas.get(offset(icon,col,(row-start)%16,256)+channel)&255;
                    expected=Math.round(source*((tint>>(16-channel*8)&255)/255f));
                }
                int actual=screen.get(pixel+channel)&255;
                IC2HMFixture.check(Math.abs(actual-expected)<=1,"GUI "+tank.fluid+" tiles native pixels at "+col+","+row+" expected="+expected+" actual="+actual);
            }
        }
    }
}
