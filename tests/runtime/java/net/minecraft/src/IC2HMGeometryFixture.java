package net.minecraft.src;

import java.util.ArrayList;
import ic2heavymachinery.fractionator.*;

public final class IC2HMGeometryFixture {
    private IC2HMGeometryFixture() {}
    public static void verify(IC2HMFixture f) {
        // Independent landmarks in the approved native model, in pixels (16px per block).
        ray(f,new double[]{40,24,-16},new double[]{40,24,1},"energy");
        ray(f,new double[]{96,4.5,8},new double[]{79,4.5,8},"oil_a");
        ray(f,new double[]{96,4.5,24},new double[]{79,4.5,24},"oil_b");
        ray(f,new double[]{96,4.5,40},new double[]{79,4.5,40},"water");
        ray(f,new double[]{-16,4.5,24},new double[]{1,4.5,24},"fuel");
        ray(f,new double[]{40,8,64},new double[]{40,8,47},"redstone");
        FractionatorTile open=f.tile(4,3,2);
        ArrayList collisions=new ArrayList();
        FractionatorRegistration.block.getCollidingBoundingBoxes(f.world,open.xCoord,open.yCoord,open.zCoord,
            AxisAlignedBB.getBoundingBoxFromPool(open.xCoord+.1,open.yCoord+.1,open.zCoord+.1,open.xCoord+.9,open.yCoord+.9,open.zCoord+.9),collisions);
        IC2HMFixture.check(collisions.isEmpty(),"authored open upper cell has no invisible full-block collision");
        int boxes=0;
        for(int y=0;y<4;y++) for(int z=0;z<3;z++) for(int x=0;x<5;x++) {
            FractionatorTile tile=f.tile(x,y,z); boxes+=FractionatorGeometry.boxes(tile).length;
        }
        IC2HMFixture.check(boxes==1147,"complete per-cell collision export survives rotation");
    }
    private static void ray(IC2HMFixture f,double[] start,double[] end,String id) {
        MovingObjectPosition hit=f.world.rayTraceBlocks(point(f,start),point(f,end));
        FractionatorTile port=f.port(id);
        IC2HMFixture.check(hit!=null && hit.blockX==port.xCoord && hit.blockY==port.yCoord && hit.blockZ==port.zCoord
            && hit.sideHit==f.face(id),"authored "+id+" connector ray/face at rotation "+f.address.facing);
    }
    private static Vec3D point(IC2HMFixture f,double[] p) {
        double x=p[0]/16-f.layout.masterX-.5,z=p[2]/16-f.layout.masterZ-.5;
        for(int i=0;i<f.address.facing;i++) { double old=x; x=-z; z=old; }
        return Vec3D.createVector(f.mx+.5+x,f.my+p[1]/16-f.layout.masterY,f.mz+.5+z);
    }
}
