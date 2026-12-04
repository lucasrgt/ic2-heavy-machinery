function px(buf, x, y, r, g, b, a) {
    if (x<0||x>15||y<0||y>15) return;
    const i=(y*16+x)*4;
    buf[i]=r; buf[i+1]=g; buf[i+2]=b; buf[i+3]=a!==undefined?a:255;
}

function makeSolidMercury() {
    const buf = Buffer.alloc(16*16*4);
    // Sphere/droplet shape, very reflective
    const c = [
        [0x58,0x60,0x70],[0x78,0x84,0x98],[0x98,0xA8,0xC0],
        [0xB8,0xC8,0xDC],[0xD8,0xE4,0xF0],[0xE8,0xF0,0xF8]
    ];
    // Main body (7x7 centered at 7.5, 8.5 — rows 5-11, cols 5-10)
    // Row 5-6: top of sphere
    px(buf,7,5,  ...c[2]); px(buf,8,5,  ...c[1]);
    px(buf,6,6,  ...c[2]); px(buf,7,6,  ...c[4]); px(buf,8,6, ...c[3]); px(buf,9,6, ...c[1]);
    // Row 7-8: middle
    px(buf,5,7,  ...c[1]); px(buf,6,7,  ...c[3]); px(buf,7,7,  ...c[5]); px(buf,8,7, ...c[4]); px(buf,9,7, ...c[2]); px(buf,10,7,...c[0]);
    px(buf,5,8,  ...c[1]); px(buf,6,8,  ...c[3]); px(buf,7,8,  ...c[4]); px(buf,8,8, ...c[3]); px(buf,9,8, ...c[2]); px(buf,10,8,...c[0]);
    // Row 9-10: bottom
    px(buf,6,9,  ...c[1]); px(buf,7,9,  ...c[2]); px(buf,8,9, ...c[2]); px(buf,9,9, ...c[1]);
    px(buf,7,10, ...c[0]); px(buf,8,10, ...c[0]);

    return buf;
}

function makeVulcanizedRubber() {
    const buf = Buffer.alloc(16*16*4);
    const dk = [0x20,0x1C,0x18];
    const md = [0x38,0x30,0x28];
    const lt = [0x50,0x44,0x38];
    const hi = [0x60,0x54,0x48];
    // Irregular rubber piece shape (like IC2 rubber but darker)
    // Body: rows 5-11, cols 4-11
    for (let y=6;y<=10;y++) for (let x=5;x<=10;x++) px(buf,x,y,...md);
    // Edges
    for (let x=5;x<=10;x++) px(buf,x,5,...lt);
    for (let x=5;x<=10;x++) px(buf,x,11,...dk);
    for (let y=5;y<=11;y++) px(buf,4,y,...lt);
    for (let y=5;y<=11;y++) px(buf,11,y,...dk);
    // Highlight streak (rubber sheen)
    px(buf,6,6,...hi); px(buf,7,6,...hi); px(buf,8,7,...hi);
    // Rounded corners
    px(buf,4,5, 0,0,0,0); px(buf,11,5, 0,0,0,0);
    px(buf,4,11, 0,0,0,0); px(buf,11,11, 0,0,0,0);
    // Sulfur specks (tiny yellow dots)
    px(buf,7,8, 0x60,0x58,0x20); px(buf,9,9, 0x58,0x50,0x1C);

    return buf;
}

function makeTar() {
    const buf = Buffer.alloc(16*16*4);
    const c0 = [0x14,0x0E,0x08];
    const c1 = [0x28,0x1C,0x14];
    const c2 = [0x3C,0x2C,0x20];
    const c3 = [0x50,0x3C,0x2C];
    const hi = [0x64,0x50,0x3C];
    // Droplet shape
    px(buf,7,4,...c2); px(buf,8,4,...c1);
    px(buf,6,5,...c2); px(buf,7,5,...c3); px(buf,8,5,...c2); px(buf,9,5,...c1);
    px(buf,5,6,...c2); px(buf,6,6,...c3); px(buf,7,6,...hi); px(buf,8,6,...c3); px(buf,9,6,...c2); px(buf,10,6,...c1);
    for (let x=5;x<=10;x++) px(buf,x,7, ...c2);
    px(buf,6,7,...c3); px(buf,7,7,...c3);
    for (let x=5;x<=10;x++) px(buf,x,8, ...c1);
    px(buf,6,8,...c2); px(buf,7,8,...c2);
    for (let x=6;x<=9;x++) px(buf,x,9, ...c1);
    for (let x=6;x<=9;x++) px(buf,x,10, ...c0);
    px(buf,7,11,...c0); px(buf,8,11,...c0);

    return buf;
}

module.exports = { makeSolidMercury, makeVulcanizedRubber, makeTar };
