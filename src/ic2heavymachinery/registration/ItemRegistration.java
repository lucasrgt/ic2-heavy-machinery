package ic2heavymachinery.registration;

import net.minecraft.src.*;
import ic2heavymachinery.*;
import ic2heavymachinery.block.*;
import ic2heavymachinery.item.*;
import ic2heavymachinery.recipe.*;
import ic2heavymachinery.tile.*;
import static ic2heavymachinery.mod_IC2HeavyMachinery.*;

public final class ItemRegistration {
    private ItemRegistration() {}
    public static void register() {
        // ======= ITEMS =======
        nickelDust = new IC2HM_ItemMaterial(ID_NICKEL_DUST - 256).setName("nickelDust").setIconPath("/item/ic2hm_nickel_dust.png");
        silverDust = new IC2HM_ItemMaterial(ID_SILVER_DUST - 256).setName("silverDust").setIconPath("/item/ic2hm_silver_dust.png");
        platinumDust = new IC2HM_ItemMaterial(ID_PLATINUM_DUST - 256).setName("platinumDust").setIconPath("/item/ic2hm_platinum_dust.png");
        cinnabarDust = new IC2HM_ItemMaterial(ID_CINNABAR_DUST - 256).setName("cinnabarDust").setIconPath("/item/ic2hm_cinnabar_dust.png");
        sulfurDust = new IC2HM_ItemMaterial(ID_SULFUR_DUST - 256).setName("sulfurDust").setIconPath("/item/ic2hm_sulfur_dust.png");
        invarBlend = new IC2HM_ItemMaterial(ID_INVAR_BLEND - 256).setName("invarBlend").setIconPath("/item/ic2hm_invar_blend.png");
        electrumBlend = new IC2HM_ItemMaterial(ID_ELECTRUM_BLEND - 256).setName("electrumBlend").setIconPath("/item/ic2hm_electrum_blend.png");
        nickelIngot = new IC2HM_ItemMaterial(ID_NICKEL_INGOT - 256).setName("nickelIngot").setIconPath("/item/ic2hm_nickel_ingot.png");
        silverIngot = new IC2HM_ItemMaterial(ID_SILVER_INGOT - 256).setName("silverIngot").setIconPath("/item/ic2hm_silver_ingot.png");
        platinumIngot = new IC2HM_ItemMaterial(ID_PLATINUM_INGOT - 256).setName("platinumIngot").setIconPath("/item/ic2hm_platinum_ingot.png");
        invarIngot = new IC2HM_ItemMaterial(ID_INVAR_INGOT - 256).setName("invarIngot").setIconPath("/item/ic2hm_invar_ingot.png");
        electrumIngot = new IC2HM_ItemMaterial(ID_ELECTRUM_INGOT - 256).setName("electrumIngot").setIconPath("/item/ic2hm_electrum_ingot.png");
        invarPlate = new IC2HM_ItemMaterial(ID_INVAR_PLATE - 256).setName("invarPlate").setIconPath("/item/ic2hm_invar_plate.png");
        platinumPlate = new IC2HM_ItemMaterial(ID_PLATINUM_PLATE - 256).setName("platinumPlate").setIconPath("/item/ic2hm_platinum_plate.png");
        heavyCircuit = new IC2HM_ItemMaterial(ID_HEAVY_CIRCUIT - 256).setName("heavyCircuit").setIconPath("/item/ic2hm_heavy_circuit.png");
        industrialCircuit = new IC2HM_ItemMaterial(ID_INDUSTRIAL_CIRCUIT - 256).setName("industrialCircuit").setIconPath("/item/ic2hm_industrial_circuit.png");
        vulcanizedRubber = new IC2HM_ItemMaterial(ID_VULCANIZED_RUBBER - 256).setName("vulcanizedRubber").setIconPath("/item/ic2hm_vulcanized_rubber.png");
        solidMercury = new IC2HM_ItemMaterial(ID_SOLID_MERCURY - 256).setName("solidMercury").setIconPath("/item/ic2hm_solid_mercury.png");
        coke = new IC2HM_ItemMaterial(ID_COKE - 256).setName("coke").setIconPath("/item/ic2hm_coke.png");
        tar = new IC2HM_ItemMaterial(ID_TAR - 256).setName("tar").setIconPath("/item/ic2hm_tar.png");

        ModLoader.AddName(nickelDust, "Nickel Dust");
        ModLoader.AddName(silverDust, "Silver Dust");
        ModLoader.AddName(platinumDust, "Platinum Dust");
        ModLoader.AddName(cinnabarDust, "Cinnabar Dust");
        ModLoader.AddName(sulfurDust, "Sulfur Dust");
        ModLoader.AddName(invarBlend, "Invar Blend");
        ModLoader.AddName(electrumBlend, "Electrum Blend");
        ModLoader.AddName(nickelIngot, "Nickel Ingot");
        ModLoader.AddName(silverIngot, "Silver Ingot");
        ModLoader.AddName(platinumIngot, "Platinum Ingot");
        ModLoader.AddName(invarIngot, "Invar Ingot");
        ModLoader.AddName(electrumIngot, "Electrum Ingot");
        ModLoader.AddName(invarPlate, "Invar Plate");
        ModLoader.AddName(platinumPlate, "Platinum Plate");
        ModLoader.AddName(heavyCircuit, "Heavy Circuit");
        ModLoader.AddName(industrialCircuit, "Industrial Circuit");
        ModLoader.AddName(vulcanizedRubber, "Vulcanized Rubber");
        ModLoader.AddName(solidMercury, "Solid Mercury");
        ModLoader.AddName(coke, "Coke");
        ModLoader.AddName(tar, "Tar");

    }
}
