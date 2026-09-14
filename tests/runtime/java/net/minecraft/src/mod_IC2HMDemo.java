package net.minecraft.src;

import java.io.*;
import net.minecraft.client.Minecraft;
import ic2heavymachinery.fractionator.*;

/** Opt-in interactive demonstration; never packaged in the release. */
public final class mod_IC2HMDemo extends BaseMod {
    private boolean opened;
    private int ticks;
    private IC2HMFixture fixture;
    private FractionatorTile master;
    public mod_IC2HMDemo() {
        if (System.getenv("IC2HM_DEMO") != null) {
            ModLoader.SetInGUIHook(this,true,false);
            ModLoader.SetInGameHook(this,true,true);
        }
    }
    public String Version() { return "ic2hm-interactive-demo-v1"; }
    public boolean OnTickInGUI(Minecraft client, GuiScreen screen) {
        if (opened) return false;
        opened=true;
        client.playerController=new PlayerControllerSP(client);
        client.startWorld("fractionator-demo","IC2 Heavy Machinery - Fractionator",173L);
        client.displayGuiScreen(null);
        return false;
    }
    public boolean OnTickInGame(Minecraft client) {
        if (client.theWorld==null || client.thePlayer==null) return true;
        try {
            if (ticks==0) prepare(client);
            if (ticks==60) {
                IC2HMFixture.check(master.process.state()==FractionatorProcess.State.RUNNING,"interactive demo running on native IC2 power");
                client.theWorld.saveWorld(true,null);
                File output=new File(System.getenv("IC2HM_DEMO"));
                IC2HMVisualFixture.capture(client,output,"demo-running");
                try (Writer writer=new FileWriter(new File(output,"ready.json"))) {
                    writer.write("{\"state\":\"RUNNING\",\"controller\":["+fixture.mx+",101,"+fixture.mz+"]}");
                }
                return false;
            }
            ticks++;
            return true;
        } catch (Exception error) { throw new IllegalStateException("Interactive demonstration failed",error); }
    }
    private void prepare(Minecraft client) throws Exception {
        int x=((int)client.thePlayer.posX>>4)*16+15,z=((int)client.thePlayer.posZ>>4)*16+15;
        fixture=new IC2HMFixture(client.theWorld,x,z);
        for (int a=-12;a<=12;a++) for (int b=-12;b<=12;b++) client.theWorld.setBlockWithNotify(x+a,99,z+b,Block.stone.blockID);
        fixture.clear(); fixture.construct();
        client.thePlayer.setPositionAndRotation(x+5,103,z+5,135,14);
        master=fixture.form(client.thePlayer);
        IC2HMNetworkFixture network=new IC2HMNetworkFixture(fixture);
        network.lever(client.thePlayer); network.connect(); network.toggle(client.thePlayer);
        network.source.energy=600000;
        master.process.oil.restore(16000); master.process.water.restore(16000); master.process.fuel.restore(4000);
        client.theWorld.setWorldTime(6000);
        client.gameSettings.hideGUI=false; client.gameSettings.renderDistance=1; client.gameSettings.difficulty=0;
        for (int slot=0;slot<36;slot++) client.thePlayer.inventory.setInventorySlotContents(slot,null);
        client.thePlayer.inventory.setInventorySlotContents(1,new ItemStack(FractionatorRegistration.wrench));
        client.thePlayer.inventory.setInventorySlotContents(2,new ItemStack(Item.bucketWater));
        client.thePlayer.inventory.setInventorySlotContents(3,new ItemStack(FractionatorRegistration.oil,1,1000));
        for (int slot=4;slot<9;slot++) client.thePlayer.inventory.setInventorySlotContents(slot,new ItemStack(FractionatorRegistration.empty));
        client.thePlayer.inventory.currentItem=0;
        client.thePlayer.addChatMessage("Fractionator: right-click controller to open GUI.");
        client.thePlayer.addChatMessage("Lever pauses; empty canisters drain the fuel outlet.");
        client.thePlayer.addChatMessage("Sneak + assembly wrench dismantles and recovers tanks.");
    }
}
