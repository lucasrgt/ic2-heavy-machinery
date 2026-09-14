const zlib = require('zlib');

function encodePNG(width, height, rgbaBuffer) {
    // RGBA buffer to PNG
    const raw = Buffer.alloc(height * (1 + width * 4));
    for (let y = 0; y < height; y++) {
        raw[y * (1 + width * 4)] = 0; // filter: none
        rgbaBuffer.copy(raw, y * (1 + width * 4) + 1, y * width * 4, (y + 1) * width * 4);
    }

    const compressed = zlib.deflateSync(raw, { level: 9 });

    function crc32(buf) {
        let crc = 0xffffffff;
        const table = new Int32Array(256);
        for (let i = 0; i < 256; i++) {
            let c = i;
            for (let j = 0; j < 8; j++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
            table[i] = c;
        }
        for (let i = 0; i < buf.length; i++) crc = table[(crc ^ buf[i]) & 0xff] ^ (crc >>> 8);
        return (crc ^ 0xffffffff) >>> 0;
    }

    function chunk(type, data) {
        const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
        const typeData = Buffer.concat([Buffer.from(type), data]);
        const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(typeData));
        return Buffer.concat([len, typeData, crc]);
    }

    const sig = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(width, 0);
    ihdr.writeUInt32BE(height, 4);
    ihdr[8] = 8; // bit depth
    ihdr[9] = 6; // color type: RGBA

    return Buffer.concat([sig, chunk('IHDR', ihdr), chunk('IDAT', compressed), chunk('IEND', Buffer.alloc(0))]);
}

function decodePNG(pngBuf) {
    // Minimal PNG decoder for importing tiles
    let pos = 8; // skip signature
    let width, height, bitDepth, colorType;
    const idatChunks = [];

    while (pos < pngBuf.length) {
        const len = pngBuf.readUInt32BE(pos);
        const type = pngBuf.slice(pos + 4, pos + 8).toString('ascii');
        const data = pngBuf.slice(pos + 8, pos + 8 + len);

        if (type === 'IHDR') {
            width = data.readUInt32BE(0);
            height = data.readUInt32BE(4);
            bitDepth = data[8];
            colorType = data[9];
        } else if (type === 'IDAT') {
            idatChunks.push(data);
        } else if (type === 'IEND') {
            break;
        }
        pos += 12 + len;
    }

    const compressed = Buffer.concat(idatChunks);
    const raw = zlib.inflateSync(compressed);

    const bpp = colorType === 6 ? 4 : colorType === 2 ? 3 : colorType === 3 ? 1 : 1;
    const stride = width * bpp;
    const rgba = Buffer.alloc(width * height * 4);

    // Unfilter
    const unfiltered = Buffer.alloc(height * stride);
    for (let y = 0; y < height; y++) {
        const filterType = raw[y * (1 + stride)];
        const rowStart = y * (1 + stride) + 1;
        const outStart = y * stride;

        for (let i = 0; i < stride; i++) {
            const x = raw[rowStart + i];
            const a = i >= bpp ? unfiltered[outStart + i - bpp] : 0;
            const b = y > 0 ? unfiltered[outStart - stride + i] : 0;
            const c = (y > 0 && i >= bpp) ? unfiltered[outStart - stride + i - bpp] : 0;

            let val;
            switch (filterType) {
                case 0: val = x; break;
                case 1: val = (x + a) & 0xff; break;
                case 2: val = (x + b) & 0xff; break;
                case 3: val = (x + Math.floor((a + b) / 2)) & 0xff; break;
                case 4: { // Paeth
                    const p = a + b - c;
                    const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
                    val = (x + (pa <= pb && pa <= pc ? a : pb <= pc ? b : c)) & 0xff;
                    break;
                }
                default: val = x;
            }
            unfiltered[outStart + i] = val;
        }
    }

    // Convert to RGBA
    for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
            const si = y * stride + x * bpp;
            const di = (y * width + x) * 4;
            if (colorType === 6) { // RGBA
                rgba[di] = unfiltered[si]; rgba[di+1] = unfiltered[si+1];
                rgba[di+2] = unfiltered[si+2]; rgba[di+3] = unfiltered[si+3];
            } else if (colorType === 2) { // RGB
                rgba[di] = unfiltered[si]; rgba[di+1] = unfiltered[si+1];
                rgba[di+2] = unfiltered[si+2]; rgba[di+3] = 255;
            }
        }
    }

    return { width, height, rgba };
}


module.exports = { encodePNG, decodePNG };
