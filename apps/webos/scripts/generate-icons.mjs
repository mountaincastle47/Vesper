import fs from "node:fs";
import path from "node:path";
import zlib from "node:zlib";

const outDir = path.resolve(process.cwd(), "webos");
fs.mkdirSync(outDir, { recursive: true });

function crc32(buf) {
  let crc = 0xffffffff;
  for (let i = 0; i < buf.length; i++) {
    crc ^= buf[i];
    for (let j = 0; j < 8; j++) {
      crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0);
    }
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function pngChunk(type, data) {
  const typeBuf = Buffer.from(type, "ascii");
  const lenBuf = Buffer.alloc(4);
  lenBuf.writeUInt32BE(data.length, 0);
  const crcInput = Buffer.concat([typeBuf, data]);
  const crcBuf = Buffer.alloc(4);
  crcBuf.writeUInt32BE(crc32(crcInput), 0);
  return Buffer.concat([lenBuf, typeBuf, data, crcBuf]);
}

function encodePng(width, height, rgba) {
  const stride = width * 4;
  const raw = Buffer.alloc((stride + 1) * height);
  for (let y = 0; y < height; y++) {
    const rowStart = y * (stride + 1);
    raw[rowStart] = 0;
    rgba.copy(raw, rowStart + 1, y * stride, y * stride + stride);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  const compressed = zlib.deflateSync(raw, { level: 6 });
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    pngChunk("IHDR", ihdr),
    pngChunk("IDAT", compressed),
    pngChunk("IEND", Buffer.alloc(0)),
  ]);
}

function distToSegment(px, py, x1, y1, x2, y2) {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const lenSq = dx * dx + dy * dy;
  if (lenSq === 0) return Math.hypot(px - x1, py - y1);
  let t = ((px - x1) * dx + (py - y1) * dy) / lenSq;
  t = Math.max(0, Math.min(1, t));
  return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
}

function smoothstep(edge0, edge1, x) {
  const t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
  return t * t * (3 - 2 * t);
}

function pointInPoly(px, py, poly) {
  let inside = false;
  for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
    const xi = poly[i][0], yi = poly[i][1];
    const xj = poly[j][0], yj = poly[j][1];
    const intersect = (yi > py) !== (yj > py) && px < ((xj - xi) * (py - yi)) / (yj - yi + 1e-9) + xi;
    if (intersect) inside = !inside;
  }
  return inside;
}

function makeMarkPolys(cx, cy, s) {
  const leftArm = [
    [cx - 0.34 * s, cy - 0.30 * s],
    [cx - 0.175 * s, cy - 0.30 * s],
    [cx, cy + 0.16 * s],
    [cx, cy + 0.36 * s],
    [cx - 0.068 * s, cy + 0.36 * s],
  ];
  const rightArm = [
    [cx + 0.34 * s, cy - 0.30 * s],
    [cx + 0.175 * s, cy - 0.30 * s],
    [cx, cy + 0.16 * s],
    [cx, cy + 0.36 * s],
    [cx + 0.068 * s, cy + 0.36 * s],
  ];
  const starCy = cy - 0.20 * s;
  const srOut = 0.095 * s;
  const srIn = 0.028 * s;
  const star = [];
  for (let k = 0; k < 8; k++) {
    const ang = -Math.PI / 2 + (k * Math.PI) / 4;
    const r = k % 2 === 0 ? srOut : srIn;
    star.push([cx + Math.cos(ang) * r, starCy + Math.sin(ang) * r]);
  }
  return { leftArm, rightArm, star, starCy };
}

function drawVesperLogo(width, height, scale) {
  const buf = Buffer.alloc(width * height * 4);
  const cx = width * 0.5;
  const cy = height * 0.52;
  const glowR = Math.min(width, height) * 0.62;
  const { leftArm, rightArm, star, starCy } = makeMarkPolys(cx, cy, scale);
  const topY = cy - 0.30 * scale;
  const spanY = Math.max(1, 0.66 * scale);
  const starGlowR = Math.max(4, 0.18 * scale);

  // 2x2 supersampling for crisp anti-aliased edges
  const samples = [
    [-0.25, -0.25],
    [0.25, -0.25],
    [-0.25, 0.25],
    [0.25, 0.25],
  ];

  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      const idx = (y * width + x) * 4;
      const distC = Math.hypot(x - cx, y - cy * 0.92);
      const glow = Math.max(0, 1 - distC / glowR);
      const gf = glow * glow;

      const dStar = Math.hypot(x - cx, y - starCy);
      const sg = Math.max(0, 1 - dStar / starGlowR);
      const sgf = sg * sg * 0.32;

      let r = 14 + gf * 24 + sgf * 230;
      let g = 12 + gf * 18 + sgf * 205;
      let b = 10 + gf * 11 + sgf * 165;

      let hitLeft = 0;
      let hitRight = 0;
      let hitStar = 0;
      for (let i = 0; i < samples.length; i++) {
        const sx = x + 0.5 + samples[i][0];
        const sy = y + 0.5 + samples[i][1];
        if (pointInPoly(sx, sy, leftArm)) hitLeft++;
        if (pointInPoly(sx, sy, rightArm)) hitRight++;
        if (pointInPoly(sx, sy, star)) hitStar++;
      }

      const alpha = Math.min(1, (hitLeft + hitRight + hitStar) / 4);
      if (alpha > 0) {
        const t = Math.max(0, Math.min(1, (y - topY) / spanY));
        // Warm tungsten-gold vertical gradient (#FAE8C6 -> #E8C284 -> #B68446)
        let gr, gg, gb;
        if (t < 0.5) {
          const u = t * 2;
          gr = 250 + (232 - 250) * u;
          gg = 232 + (194 - 232) * u;
          gb = 198 + (132 - 198) * u;
        } else {
          const u = (t - 0.5) * 2;
          gr = 232 + (182 - 232) * u;
          gg = 194 + (132 - 194) * u;
          gb = 132 + (70 - 132) * u;
        }
        // Subtle bevel brightness difference between left/right arms
        const bevel = hitLeft > hitRight ? 12 : hitRight > hitLeft ? -10 : 0;
        r = r * (1 - alpha) + Math.min(255, Math.max(0, gr + bevel)) * alpha;
        g = g * (1 - alpha) + Math.min(255, Math.max(0, gg + bevel * 0.85)) * alpha;
        b = b * (1 - alpha) + Math.min(255, Math.max(0, gb + bevel * 0.65)) * alpha;
      }

      buf[idx] = Math.round(Math.max(0, Math.min(255, r)));
      buf[idx + 1] = Math.round(Math.max(0, Math.min(255, g)));
      buf[idx + 2] = Math.round(Math.max(0, Math.min(255, b)));
      buf[idx + 3] = 255;
    }
  }

  return encodePng(width, height, buf);
}

const forceRegen = process.argv.includes("--force");
if (forceRegen || !fs.existsSync(path.join(outDir, "icon.png"))) {
  fs.writeFileSync(path.join(outDir, "icon.png"), drawVesperLogo(80, 80, 68));
}
if (forceRegen || !fs.existsSync(path.join(outDir, "largeIcon.png"))) {
  fs.writeFileSync(path.join(outDir, "largeIcon.png"), drawVesperLogo(130, 130, 110));
}
if (forceRegen || !fs.existsSync(path.join(outDir, "splashBackground.png"))) {
  fs.writeFileSync(path.join(outDir, "splashBackground.png"), drawVesperLogo(1920, 1080, 320));
}
console.log("Generated Vesper webos/icon.png (80x80), webos/largeIcon.png (130x130), webos/splashBackground.png (1920x1080)");

// Also generate Windows PNG/ICO if requested via --win-icons
if (process.argv.includes("--win-icons")) {
  const winIconDir = path.resolve(process.cwd(), "..", "windows", "src-tauri", "icons");
  if (fs.existsSync(winIconDir)) {
    const png256 = drawVesperLogo(256, 256, 232);
    fs.writeFileSync(path.join(winIconDir, "icon.png"), png256);
    // Single-image PNG-encoded ICO container (supported by Windows Vista+ & Tauri)
    const header = Buffer.alloc(6);
    header.writeUInt16LE(0, 0); // reserved
    header.writeUInt16LE(1, 2); // ICO type
    header.writeUInt16LE(1, 4); // 1 image
    const entry = Buffer.alloc(16);
    entry[0] = 0; // 256px
    entry[1] = 0; // 256px
    entry[2] = 0;
    entry[3] = 0;
    entry.writeUInt16LE(1, 4); // color planes
    entry.writeUInt16LE(32, 6); // bpp
    entry.writeUInt32LE(png256.length, 8);
    entry.writeUInt32LE(22, 12); // offset
    fs.writeFileSync(path.join(winIconDir, "icon.ico"), Buffer.concat([header, entry, png256]));
    console.log("Generated Vesper Windows icon.png and icon.ico (256x256)");
  }
}
