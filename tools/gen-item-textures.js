const fs = require('fs');
const path = require('path');
const { encodePNG, decodePNG } = require('./png');
const { extractTile, recolorTile, makeCircuit, makeIndustrialCircuit } = require('./item-transforms');
const { makeSolidMercury, makeVulcanizedRubber, makeTar } = require('./item-shapes');
const { nickelPalette, silverPalette, platinumPalette, cinnabarPalette, sulfurPalette, invarPalette, electrumPalette, invarPlatePalette, platinumPlatePalette, cokePalette } = require('./item-palettes');
if (process.argv.length < 4) throw new Error('Usage: node tools/gen-item-textures.js <IC2 item_0.png> <vanilla items.png> [output directory]');
const ic2Atlas = decodePNG(fs.readFileSync(process.argv[2]));
const vanillaAtlas = decodePNG(fs.readFileSync(process.argv[3]));
const assetsDir = process.argv[4] || path.join(__dirname, '..', 'src/ic2heavymachinery/assets/item');
fs.mkdirSync(assetsDir, { recursive: true });
const ironDustIC2 = extractTile(ic2Atlas, 1, 0);
const ironIngotVanilla = extractTile(vanillaAtlas, 7, 1);
const ironPlateIC2 = extractTile(ic2Atlas, 7, 4);
const advancedCircuitIC2 = extractTile(ic2Atlas, 1, 6);
const items = [];
function gen(name, srcTile, palette) {
    const result = recolorTile(srcTile, palette);
    fs.writeFileSync(path.join(assetsDir, name), encodePNG(16, 16, result));
    items.push(name);
}
function saveCustom(name, buf) {
    fs.writeFileSync(path.join(assetsDir, name), encodePNG(16, 16, buf));
    items.push(name);
}
function makeCoke() {
    const coalVanilla = extractTile(vanillaAtlas, 7, 0);
    return recolorTile(coalVanilla, cokePalette);
}
gen('ic2hm_nickel_dust.png', ironDustIC2, nickelPalette);
gen('ic2hm_silver_dust.png', ironDustIC2, platinumPalette);
gen('ic2hm_platinum_dust.png', ironDustIC2, silverPalette);
gen('ic2hm_cinnabar_dust.png', ironDustIC2, cinnabarPalette);
gen('ic2hm_sulfur_dust.png', ironDustIC2, sulfurPalette);
gen('ic2hm_invar_blend.png', ironDustIC2, invarPalette);
gen('ic2hm_electrum_blend.png', ironDustIC2, electrumPalette);
gen('ic2hm_nickel_ingot.png', ironIngotVanilla, nickelPalette);
gen('ic2hm_silver_ingot.png', ironIngotVanilla, platinumPalette);
gen('ic2hm_platinum_ingot.png', ironIngotVanilla, silverPalette);
gen('ic2hm_invar_ingot.png', ironIngotVanilla, invarPalette);
gen('ic2hm_electrum_ingot.png', ironIngotVanilla, electrumPalette);
gen('ic2hm_invar_plate.png', ironPlateIC2, invarPlatePalette);
gen('ic2hm_platinum_plate.png', ironPlateIC2, platinumPlatePalette);
saveCustom('ic2hm_heavy_circuit.png', makeCircuit(advancedCircuitIC2, 0.33, 1.0, [255, 0, 0]));
saveCustom('ic2hm_industrial_circuit.png', makeIndustrialCircuit(advancedCircuitIC2));
saveCustom('ic2hm_solid_mercury.png', makeSolidMercury());
saveCustom('ic2hm_vulcanized_rubber.png', makeVulcanizedRubber());
saveCustom('ic2hm_coke.png', makeCoke());
saveCustom('ic2hm_tar.png', makeTar());
console.log(`Generated ${items.length} item textures:`);
items.forEach(n => console.log(`  ${n}`));
console.log('\nDone!');
