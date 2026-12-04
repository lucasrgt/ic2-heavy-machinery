function extractTile(atlas, tileX, tileY) {
    const buf = Buffer.alloc(16*16*4);
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
        const si = ((tileY*16+y) * atlas.width + (tileX*16+x)) * 4;
        const di = (y*16+x) * 4;
        buf[di] = atlas.rgba[si]; buf[di+1] = atlas.rgba[si+1];
        buf[di+2] = atlas.rgba[si+2]; buf[di+3] = atlas.rgba[si+3];
    }
    return buf;
}

function recolorTile(srcBuf, palette) {
    const out = Buffer.alloc(16*16*4);
    for (let i = 0; i < 16*16; i++) {
        const si = i * 4;
        const r = srcBuf[si], g = srcBuf[si+1], b = srcBuf[si+2], a = srcBuf[si+3];
        if (a === 0) { out[si]=0; out[si+1]=0; out[si+2]=0; out[si+3]=0; continue; }
        const lum = Math.round(0.299*r + 0.587*g + 0.114*b);
        const t = lum / 255;
        const idx = t * (palette.length - 1);
        const lo = Math.floor(idx);
        const hi = Math.min(lo+1, palette.length-1);
        const frac = idx - lo;
        out[si]   = Math.round(palette[lo][0]*(1-frac) + palette[hi][0]*frac);
        out[si+1] = Math.round(palette[lo][1]*(1-frac) + palette[hi][1]*frac);
        out[si+2] = Math.round(palette[lo][2]*(1-frac) + palette[hi][2]*frac);
        out[si+3] = a;
    }
    return out;
}

function rgb2hsl(r, g, b) {
    r /= 255; g /= 255; b /= 255;
    const max = Math.max(r, g, b), min = Math.min(r, g, b);
    let h, s, l = (max + min) / 2;
    if (max === min) { h = s = 0; }
    else {
        const d = max - min;
        s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
        if (max === r) h = ((g - b) / d + (g < b ? 6 : 0)) / 6;
        else if (max === g) h = ((b - r) / d + 2) / 6;
        else h = ((r - g) / d + 4) / 6;
    }
    return [h, s, l];
}

function hsl2rgb(h, s, l) {
    if (s === 0) { const v = Math.round(l * 255); return [v, v, v]; }
    function hue2rgb(p, q, t) {
        if (t < 0) t += 1; if (t > 1) t -= 1;
        if (t < 1/6) return p + (q - p) * 6 * t;
        if (t < 1/2) return q;
        if (t < 2/3) return p + (q - p) * (2/3 - t) * 6;
        return p;
    }
    const q = l < 0.5 ? l * (1 + s) : l + s - l * s;
    const p = 2 * l - q;
    return [
        Math.round(hue2rgb(p, q, h + 1/3) * 255),
        Math.round(hue2rgb(p, q, h) * 255),
        Math.round(hue2rgb(p, q, h - 1/3) * 255),
    ];
}

function makeCircuit(srcBuf, bodyHue, bodySatMul, pinColor) {
    const out = Buffer.alloc(16*16*4);
    for (let i = 0; i < 16*16; i++) {
        const si = i * 4;
        const r = srcBuf[si], g = srcBuf[si+1], b = srcBuf[si+2], a = srcBuf[si+3];
        if (a === 0) { out[si]=0; out[si+1]=0; out[si+2]=0; out[si+3]=0; continue; }
        // Pin tips: pure red (255,0,0)
        if (r === 255 && g === 0 && b === 0) {
            out[si] = pinColor[0]; out[si+1] = pinColor[1]; out[si+2] = pinColor[2]; out[si+3] = 255;
        } else {
            // PCB body: hue-shift
            const [h, s, l] = rgb2hsl(r, g, b);
            const newS = Math.min(1, s * bodySatMul);
            const [nr, ng, nb] = hsl2rgb(bodyHue, newS, l);
            out[si] = nr; out[si+1] = ng; out[si+2] = nb; out[si+3] = a;
        }
    }
    return out;
}

function makeIndustrialCircuit(srcBuf) {
    const out = Buffer.alloc(16*16*4);
    for (let i = 0; i < 16*16; i++) {
        const si = i * 4;
        const r = srcBuf[si], g = srcBuf[si+1], b = srcBuf[si+2], a = srcBuf[si+3];
        if (a === 0) { out[si]=0; out[si+1]=0; out[si+2]=0; out[si+3]=0; continue; }
        if (r === 255 && g === 0 && b === 0) {
            // Pin tips: red (like IC2 originals)
            out[si] = 255; out[si+1] = 0; out[si+2] = 0; out[si+3] = 255;
        } else {
            // PCB body: convert to very dark gray with slight purple tint
            const lum = Math.round(0.299*r + 0.587*g + 0.114*b);
            // Darken (0.50 factor) and add subtle purple
            const dark = Math.round(lum * 0.50);
            out[si]   = Math.min(255, dark + 8);  // slight red
            out[si+1] = dark;
            out[si+2] = Math.min(255, dark + 5);  // slight blue
            out[si+3] = a;
        }
    }
    return out;
}

module.exports = { extractTile, recolorTile, rgb2hsl, hsl2rgb, makeCircuit, makeIndustrialCircuit };
