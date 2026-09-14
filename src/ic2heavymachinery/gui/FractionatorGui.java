package ic2heavymachinery.gui;

import ic2heavymachinery.container.FractionatorContainer;
import ic2heavymachinery.fractionator.*;
import ic2heavymachinery.render.FractionatorLiquidFX;
import net.minecraft.src.*;
import org.lwjgl.opengl.GL11;

/** Plain native GuiContainer displaying the authored Butter sprites and live machine observations. */
public final class FractionatorGui extends GuiContainer {
    private final FractionatorTile master;
    private int mouseX, mouseY;
    public FractionatorGui(InventoryPlayer player, FractionatorTile master) {
        super(new FractionatorContainer(player,master));
        this.master = master;
    }
    @Override public void drawScreen(int x, int y, float partial) {
        mouseX = x; mouseY = y;
        super.drawScreen(x,y,partial);
    }
    @Override protected void drawGuiContainerBackgroundLayer(float partial) {
        int x = (width-xSize)/2, y = (height-ySize)/2;
        GL11.glColor4f(1,1,1,1);
        bind("gui-0"); drawTexturedModalRect(x,y,0,0,xSize,ySize);
        FractionatorProcess p = master.process;
        bind("gui-100");
        fill(x,y,17,21,18,44,p.energy(),FractionatorProcess.ENERGY_CAPACITY);
        FractionatorRecipe recipe = p.batch() == null ? FractionatorConfig.recipe : p.batch();
        int progress = p.progress() == 0 ? 0 : p.progress()*24/recipe.ticks+1;
        if (progress > 0) drawTexturedModalRect(x+104,y+35,104,35,progress,16);
        liquid(x+52,y+22,p.water.amount(),p.water.capacity,Block.waterMoving.blockIndexInTexture,0xffffff);
        liquid(x+78,y+22,p.oil.amount(),p.oil.capacity,FractionatorLiquidFX.overlayIndex(),0x8c5928);
        liquid(x+139,y+22,p.fuel.amount(),p.fuel.capacity,FractionatorLiquidFX.overlayIndex(),0xffc64b);
        GL11.glColor4f(1,1,1,1);
        bind("gui-tank-overlay"); drawTexturedModalRect(x,y,0,0,xSize,ySize);
    }
    /** Tile the actual animated terrain sprite at native pixel density, like Retronism. */
    private void liquid(int x, int y, int amount, int capacity, int texture, int tint) {
        if (amount <= 0) return;
        int height = Math.max(1,Math.min(42,amount*42/capacity)), top = y+42-height;
        mc.renderEngine.bindTexture(mc.renderEngine.getTexture("/terrain.png"));
        GL11.glColor4f((tint>>16&255)/255f,(tint>>8&255)/255f,(tint&255)/255f,1);
        for (int row=top; row<y+42; row+=16)
            drawTexturedModalRect(x,row,(texture&15)*16,(texture>>4)*16,16,Math.min(16,y+42-row));
    }
    private void bind(String name) { mc.renderEngine.bindTexture(mc.renderEngine.getTexture("/fractionator/"+name+".png")); }
    private void fill(int x, int y, int gx, int gy, int w, int h, int amount, int capacity) {
        if (amount <= 0) return;
        int pixels = Math.max(1, Math.min(h,amount*h/capacity));
        drawTexturedModalRect(x+gx,y+gy+h-pixels,gx,gy+h-pixels,w,pixels);
    }
    @Override protected void drawGuiContainerForegroundLayer() {
        String title = "Fractionator";
        fontRenderer.drawString(title,(xSize-fontRenderer.getStringWidth(title))/2,6,0x404040);
        int x = mouseX-(width-xSize)/2, y = mouseY-(height-ySize)/2;
        FractionatorProcess p = master.process;
        String text = null;
        if (y >= 21 && y < 65) {
            if (x >= 17 && x < 35) text = p.energy()+" / 64000 EU (HV 512)";
            else if (x >= 51 && x < 69) text = "Water: "+p.water.amount()+" / 16000 mB";
            else if (x >= 77 && x < 95) text = "Crude oil: "+p.oil.amount()+" / 16000 mB";
            else if (x >= 138 && x < 156) text = "Fuel: "+p.fuel.amount()+" / 16000 mB";
            else if (x >= 104 && x < 129 && y >= 35 && y < 51) text = status(p);
        }
        if (text == null) return;
        int w = fontRenderer.getStringWidth(text), tx = Math.min(x+8,xSize-w-2), ty = y-12;
        drawGradientRect(tx-3,ty-3,tx+w+3,ty+11,0xf0100010,0xf0100010);
        fontRenderer.drawStringWithShadow(text,tx,ty,0xffffff);
    }
    private static String status(FractionatorProcess p) {
        switch (p.state()) {
            case REDSTONE_OFF: return "Paused: redstone off";
            case INPUT_MISSING: return "Waiting for crude oil / water";
            case OUTPUT_FULL: return "Paused: fuel output full";
            case NO_ENERGY: return "Paused: insufficient EU";
            case RUNNING: return "Processing: "+p.progress()+" ticks";
            default: return "Structure incomplete";
        }
    }
}
