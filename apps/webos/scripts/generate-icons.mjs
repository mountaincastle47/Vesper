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

function drawVesperLogo(width, height, scale) {
  const buf = Buffer.alloc(width * height * 4);
  const cx = width * 0.5;
  const cy = height * 0.5;
  const glowR = Math.min(width, height) * 0.58;

  // Geometric Vesper "V" emblem — warm tungsten (#F2D3A4) on obsidian (#0E0C0A)
  const s = scale;
  const topY = cy - 0.30 * s;
  const botY = cy + 0.32 * s;
  const leftX = cx - 0.27 * s;
  const rightX = cx + 0.27 * s;
  const stroke = Math.max(1.8, 0.068 * s);

  // Subtle evening star dot above the V
  const dotY = cy - 0.22 * s;
  const dotR = Math.max(1.5, 0.045 * s);

  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      const idx = (y * width + x) * 4;
      const distC = Math.hypot(x - cx, y - cy);
      const glow = Math.max(0, 1 - distC / glowR);
      const gf = glow * glow;

      // Obsidian #0E0C0A base + warm tungsten ambient glow
      let r = 14 + gf * 38;
      let g = 12 + gf * 28;
      let b = 10 + gf * 16;

      const d1 = distToSegment(x, y, leftX, topY, cx, botY);
      const d2 = distToSegment(x, y, rightX, topY, cx, botY);
      const dv = Math.min(d1, d2);
      const aV = 1 - smoothstep(stroke * 0.72, stroke * 1.12, dv);
      const dDot = Math.hypot(x - cx, y - dotY);
      const aDot = 1 - smoothstep(dotR * 0.65, dotR * 1.15, dDot);

      const alpha = Math.max(aV, aDot);
      if (alpha > 0) {
        r = r * (1 - alpha) + 242 * alpha;
        g = g * (1 - alpha) + 211 * alpha;
        b = b * (1 - alpha) + 164 * alpha;
      }

      buf[idx] = Math.round(Math.max(0, Math.min(255, r)));
      buf[idx + 1] = Math.round(Math.max(0, Math.min(255, g)));
      buf[idx + 2] = Math.round(Math.max(0, Math.min(255, b)));
      buf[idx + 3] = 255;
    }
  }

  return encodePng(width, height, buf);
}

fs.writeFileSync(path.join(outDir, "icon.png"), drawVesperLogo(80, 80, 72));
fs.writeFileSync(path.join(outDir, "largeIcon.png"), drawVesperLogo(130, 130, 118));
fs.writeFileSync(path.join(outDir, "splashBackground.png"), drawVesperLogo(1920, 1080, 260));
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
