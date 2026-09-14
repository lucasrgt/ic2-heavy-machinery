package ic2heavymachinery.render;

import aero.modellib.Aero_MeshRenderer;
import aero.modellib.model.Aero_MeshModel;
import aero.modellib.model.Aero_ObjLoader;
import aero.modellib.render.Aero_RenderOptions;
import ic2heavymachinery.fractionator.*;
import net.minecraft.src.*;

/** Each formed cell renders its clipped piece through AeroModelLib, including across chunk boundaries. */
public final class FractionatorRenderer extends TileEntitySpecialRenderer {
    private static final Aero_MeshModel[][] MODELS = new Aero_MeshModel[60][7];
    private static final Aero_RenderOptions SOLID = Aero_RenderOptions.builder().cullFaces(true).alphaClip(.1f).build();
    private static final Aero_RenderOptions GLOW = Aero_RenderOptions.builder().cullFaces(true).alphaClip(.01f).blend(true).build();
    @Override public void renderTileEntityAt(TileEntity value, double x, double y, double z, float partialTick) {
        FractionatorTile tile = (FractionatorTile)value;
        FractionatorTile master = tile.master();
        if (master == null || !tile.configured || tile.dismantling) return;
        FractionatorProcess process = master.process;
        int state = process.state() == FractionatorProcess.State.RUNNING ? 1 : 0;
        int phase = flowPhase(tile.worldObj.getWorldTime());
        int cell = FractionatorGeometry.cell(tile), mask = FractionatorGeometry.mask(cell);
        float light = tile.worldObj.getLightBrightness(tile.xCoord, tile.yCoord+1, tile.zCoord);
        for (int texture = 0; texture < 7; texture++) {
            if ((mask & (1 << texture)) == 0) continue;
            if (MODELS[cell][texture] == null) MODELS[cell][texture] = Aero_ObjLoader.load("/fractionator/cell-"+cell+"-"+texture+".obj");
            String path = "/fractionator/texture-"+texture;
            if (texture == 0 || texture == 2) {
                int level = texture == 0 ? waterLevel(process.water.amount()) : fuelLevel(process.fuel.amount());
                path += "-"+state+"-"+level+"-"+phase;
            }
            bindTextureByName(path+".png");
            Aero_MeshRenderer.renderModelAtRest(MODELS[cell][texture], x, y, z, -90*tile.facing, light, SOLID);
            if (state == 1 && (texture == 0 || texture == 2)) {
                bindTextureByName("/fractionator/emission-"+texture+"-1.png");
                Aero_MeshRenderer.renderModelAtRest(MODELS[cell][texture], x, y, z, -90*tile.facing, 1, GLOW);
            }
        }
    }
    public static int fuelLevel(int amount) { return Math.min(10, amount*10/16000); }
    public static int waterLevel(int amount) { return amount <= 0 ? 0 : Math.min(3, (amount*3+15999)/16000); }
    /** Slow visible reservoir motion: 0.8 seconds per frame, 3.2 seconds per cycle. */
    public static int flowPhase(long worldTick) { return (int)(worldTick/16 % 4); }
}
