package net.minecraft.src;

import java.io.*;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import ic2heavymachinery.fractionator.*;

/** Opt-in acceptance fixture. Never included in a release jar. */
public final class mod_IC2HMProof extends BaseMod {
    private int ticks;
    private IC2HMFixture fixture;
    private FractionatorTile master;
    private IC2HMNetworkFixture network;
    private int pausedProgress, pausedEnergy;
    private boolean done;
    private int recoveredPauses;
    private final File root;
    private final IC2HMProofSelection selection=new IC2HMProofSelection();
    public mod_IC2HMProof() {
        String path=System.getenv("IC2HM_PROOF_ROOT"); root=path==null?null:new File(path);
        if(root!=null) {
            ModLoader.SetInGameHook(this,true,true);
            ModLoader.SetInGUIHook(this,true,false);
            ModLoader.RegisterTileEntity(IC2HMTankProof.class,"IC2HM_TestReceiver");
        }
    }
    @Override public String Version() { return "ic2hm-proof-v1"; }
    @Override public boolean OnTickInGUI(Minecraft client,GuiScreen screen) {
        if(root==null) return false;
        // Beta opens this pause menu on focus loss; controlled tests must keep ticking.
        if(screen instanceof GuiIngameMenu && client.theWorld!=null) {
            recoveredPauses++;
            System.out.println("IC2HM_PROOF_RESUME phase="+ticks);
            client.displayGuiScreen(null);
            client.isGamePaused=false;
        }
        return true;
    }
    @Override public boolean OnTickInGame(Minecraft client) {
        if(done || root==null || client.theWorld==null) return !done;
        try { step(client); }
        catch(Throwable error) { error.printStackTrace(); record("FAILED",error.toString()); done=true; }
        return !done;
    }
    private void step(Minecraft client) throws Exception {
        if(ticks==0) {
            int x=((int)client.thePlayer.posX >> 4)*16+15,z=((int)client.thePlayer.posZ >> 4)*16+15;
            fixture=new IC2HMFixture(client.theWorld,x,z);
            for(int a=-12;a<=12;a++) for(int b=-12;b<=12;b++) client.theWorld.setBlockWithNotify(x+a,99,z+b,Block.stone.blockID);
            fixture.clear();
            client.thePlayer.setPositionAndRotation(x+8,103,z+8,135,15);
            boolean expected=Boolean.parseBoolean(System.getenv("IC2HM_PROOF_BUILDCRAFT"));
            IC2HMFixture.check(FractionatorIntegration.buildCraft==expected,"optional BuildCraft detection");
            if(selection.has("formation")) fixture.formationAndPorts(client.thePlayer);
            fixture.facing(0); fixture.construct(); master=fixture.form(client.thePlayer);
            network=new IC2HMNetworkFixture(fixture); network.lever(client.thePlayer);
            client.theWorld.setWorldTime(6000);
            client.gameSettings.renderDistance=1; client.gameSettings.thirdPersonView=false;
            client.gameSettings.hideGUI=true;
            record("RUNNING","formation and port assertions passed");
            if(selection.has("fluids") && !selection.has("process") && !selection.has("visual")) {
                master.process.oil.restore(1000); master.process.water.restore(100); master.process.fuel.restore(16000);
                network.toggle(client.thePlayer); pausedEnergy=0;
            }
        }
        if(ticks==5) {
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.REDSTONE_OFF,"unpowered stopped state");
            IC2HMVisualFixture.capture(client,root,"state-redstone-off");
            IC2HMVisualFixture.smoke(client,fixture,false); IC2HMVisualFixture.audio(client,false);
            network.toggle(client.thePlayer);
        }
        if(ticks==10) {
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.INPUT_MISSING,"missing inputs state");
            IC2HMVisualFixture.capture(client,root,"state-input-missing");
            fixture.port("oil_a").fill(fixture.face("oil_a"),master.process.oil.fluid,1000,false);
            fixture.port("water").fill(fixture.face("water"),master.process.water.fluid,100,false);
        }
        if(ticks==15) {
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.NO_ENERGY,"no EU state");
            IC2HMVisualFixture.capture(client,root,"state-no-energy");
            IC2HMFixture.check(master.process.oil.amount()==1000 && master.process.water.amount()==100,"no energy consumes no fluids");
            network.connect();
        }
        if(ticks==40) {
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.RUNNING && master.process.progress()>0,"actual MFSU cable runs recipe");
            IC2HMFixture.check(network.source.energy<102400 && network.cable.isAddedToEnergyNet(),"real EnergyNet delivery");
            IC2HMVisualFixture.capture(client,root,"state-running");
            if(selection.has("visual")) { IC2HMVisualFixture.models(); IC2HMVisualFixture.smoke(client,fixture,true); IC2HMVisualFixture.audio(client,true); }
            pausedProgress=master.process.progress(); network.toggle(client.thePlayer);
        }
        if(ticks==45) {
            IC2HMFixture.check(master.process.progress()==pausedProgress && master.process.state()==FractionatorProcess.State.REDSTONE_OFF,"redstone pauses recipe clock");
            network.toggle(client.thePlayer);
        }
        if(ticks==55) {
            network.disconnect(); pausedProgress=master.process.progress(); pausedEnergy=master.process.energy();
        }
        if(ticks==65) {
            IC2HMFixture.check(master.process.progress()==pausedProgress+10 && master.process.energy()==pausedEnergy-640,"ten real ticks consume exactly 640 EU");
            reload(client);
        }
        if(ticks==260) {
            IC2HMFixture.check(master.process.batches()==1 && master.process.progress()==0,"one complete 200 tick recipe");
            IC2HMFixture.check(master.process.oil.amount()==0 && master.process.water.amount()==0 && master.process.fuel.amount()==1000,"1000 oil plus 100 water produces exactly 1000 fuel");
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.INPUT_MISSING,"finished machine waits for input");
            master.process.fuel.fill(master.process.fuel.fluid,15000,false);
            fixture.port("oil_a").fill(fixture.face("oil_a"),master.process.oil.fluid,1000,false);
            fixture.port("water").fill(fixture.face("water"),master.process.water.fluid,100,false);
            pausedEnergy=master.process.energy();
        }
        if(ticks==270) {
            IC2HMFixture.check(master.process.state()==FractionatorProcess.State.OUTPUT_FULL && master.process.progress()==0
                && master.process.energy()==pausedEnergy && master.process.oil.amount()==1000 && master.process.water.amount()==100,"blocked output pauses before consuming EU or fluids");
            IC2HMVisualFixture.capture(client,root,"state-output-full");
            IC2HMVisualFixture.smoke(client,fixture,false); IC2HMVisualFixture.audio(client,false);
            if(selection.has("fluids")) {
                IC2HMFluidFixture.transfers(fixture,master,client.thePlayer);
                IC2HMFluidFixture.teardown(fixture,client.thePlayer);
            } else {
                FractionatorStructure.dismantle(master,Integer.MIN_VALUE,-1,Integer.MIN_VALUE);
                fixture.clear(); fixture.construct();
            }
            master=fixture.form(client.thePlayer);
        }
        if(ticks==290) {
            if(selection.has("buildcraft")) IC2HMBuildcraftFixture.start(fixture);
        }
        if(selection.has("buildcraft")) {
            if(ticks>=295 && ticks<345 || ticks>=400 && ticks<450 || ticks>=490 && ticks<540) IC2HMBuildcraftFixture.fill();
            if(ticks==390) IC2HMBuildcraftFixture.oilDelivered();
            if(ticks==480) IC2HMBuildcraftFixture.wrongRejected("water","fuel");
            if(ticks==570) IC2HMBuildcraftFixture.wrongRejected("fuel",null);
        }
        if(ticks==590) {
            IC2HMVisualFixture.textures(client);
            network=new IC2HMNetworkFixture(fixture); network.lever(client.thePlayer); network.toggle(client.thePlayer);
            master.process.oil.restore(16000); master.process.water.restore(16000);
            for(int i=0;i<125;i++) master.process.inject(512);
        }
        if(ticks>=600 && ticks<=650 && ticks%5==0) {
            int level=(ticks-600)/5; master.process.fuel.restore(level*1600); master.process.water.restore(level*1600);
        }
        if(ticks>=603 && ticks<=653 && ticks%5==3) {
            int level=(ticks-603)/5;
            IC2HMFixture.check(ic2heavymachinery.render.FractionatorRenderer.fuelLevel(master.process.fuel.amount())==level,"live fuel gauge level "+level);
            IC2HMVisualFixture.capture(client,root,"fuel-"+String.format("%03d",level*10));
        }
        if(ticks==660) {
            client.thePlayer.setPositionAndRotation(fixture.mx+5,103,fixture.mz+5,135,14);
            IC2HMVisualFixture.inventory(client,master);
            client.displayGuiScreen(new ic2heavymachinery.gui.FractionatorGui(client.thePlayer.inventory,master));
        }
        if(ticks==665) {
            IC2HMFixture.check(client.currentScreen instanceof ic2heavymachinery.gui.FractionatorGui,"native Butter-derived GUI remains open and usable");
            IC2HMLiquidVisualFixture.verify(client,master);
            IC2HMVisualFixture.capture(client,root,"gui-full");
            master.process.fuel.restore(8000); master.process.water.restore(8000); master.process.oil.restore(8000);
        }
        if(ticks==670) {
            IC2HMLiquidVisualFixture.verify(client,master);
            IC2HMVisualFixture.capture(client,root,"gui-half");
        }
        if(ticks==672) client.displayGuiScreen(new GuiIngameMenu());
        if(ticks==675) {
            IC2HMFixture.check(recoveredPauses>0,"controlled proof recovers a native pause menu and continues ticking");
            client.displayGuiScreen(null);
            client.theWorld.saveWorld(true,null);
        }
        if(ticks==700) IC2HMLegacyFixture.start(fixture);
        if(ticks==720) IC2HMLegacyFixture.midpoint();
        if(ticks==910) IC2HMLegacyFixture.finish();
        client.thePlayer.setPositionAndRotation(fixture.mx+5,103,fixture.mz+5,135,14);
        client.thePlayer.motionX=client.thePlayer.motionY=client.thePlayer.motionZ=0;
        int next=selection.next(ticks);
        if(next<0) {
            record("PASS",selection.names()); done=true;
            // The provider must still receive its final tick and CLOSE after acceptance.
            client.displayGuiScreen(new GuiIngameMenu());
        }
        ticks=next;
    }
    private void reload(Minecraft client) throws Exception {
        int progress=master.process.progress(),energy=master.process.energy();
        NBTTagCompound tag=new NBTTagCompound(); master.writeToNBT(tag);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream(); CompressedStreamTools.writeGzippedCompoundToOutputStream(tag,bytes);
        NBTTagCompound decoded=CompressedStreamTools.func_1138_a(new ByteArrayInputStream(bytes.toByteArray()));
        FractionatorTile restored=(FractionatorTile)TileEntity.createAndLoadEntity(decoded);
        IC2HMFixture.check(restored.process.progress()==progress && restored.process.energy()==energy,"compressed NBT exact clock and EU");
        client.theWorld.saveWorld(true,null); World old=client.theWorld;
        client.changeWorld1(null);
        client.startWorld(System.getProperty("worldline.legacy.testkit.world"),"Worldline TestKit",173L);
        client.displayGuiScreen(null);
        IC2HMFixture.check(client.theWorld!=old,"disk reload creates fresh world instance");
        fixture=new IC2HMFixture(client.theWorld,fixture.mx,fixture.mz);
        master=fixture.tile(fixture.layout.masterX,fixture.layout.masterY,fixture.layout.masterZ);
        IC2HMFixture.check(master.process.progress()==progress && master.process.energy()==energy && master.process.oil.amount()==1000
            && master.process.water.amount()==100 && FractionatorStructure.intact(master),"actual saved machine and all parts survive reload");
    }
    private void record(String status,String detail) {
        try {
            root.mkdirs(); Properties values=new Properties(); values.setProperty("status",status);
            values.setProperty("detail",detail); values.setProperty("ticks",Integer.toString(ticks));
            values.setProperty("suites",selection.names()); values.setProperty("assertions",Integer.toString(IC2HMFixture.assertions));
            values.setProperty("buildcraft",Boolean.toString(FractionatorIntegration.buildCraft));
            try(FileOutputStream output=new FileOutputStream(new File(root,"runtime.properties"))) { values.store(output,"Actual Beta 1.7.3 runtime evidence"); }
        } catch(IOException error) { throw new IllegalStateException(error); }
    }
}
