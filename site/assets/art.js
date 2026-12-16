"use strict";
const palettes = [
  // Tidal silk
  [
    ["#f3fafb", "#c8e6ec", "#89c7d9", "#b0abdc", "#ffe4bd", "#ffffff"],
    ["#0e182b", "#1b3045", "#28778b", "#585687", "#b38c84", "#bcedff"]
  ],
  // Porcelain petals
  [
    ["#fff6f1", "#f7dace", "#efac9c", "#c4a0c2", "#fff0b1", "#ffffff"],
    ["#21182c", "#412539", "#935358", "#704570", "#c28963", "#ffddce"]
  ],
  // Mist in the hills
  [
    ["#f8faf1", "#d2e4db", "#86b9ac", "#7199ad", "#ffd39c", "#ffffff"],
    ["#081e28", "#183c41", "#367269", "#234866", "#ba9267", "#bdece2"]
  ],
  // Orbital light
  [
    ["#f5f4ff", "#dbdaf7", "#97b5ee", "#bf9bd6", "#ffdeaa", "#ffffff"],
    ["#10132d", "#26294b", "#3d659c", "#744981", "#a6827c", "#d6e4ff"]
  ]
];
export const artNames = [
  ["\u6F6E\u6C50\u4E1D\u7EF8", "Tidal Silk"],
  ["\u74F7\u5149\u82B1\u74E3", "Porcelain Petals"],
  ["\u96FE\u5C71", "Misty Hills"],
  ["\u661F\u73AF", "Orbital Light"],
  ["\u6781\u5149\u5CE1\u6E7E", "Aurora Fjord"],
  ["\u843D\u65E5\u6D77\u6E7E", "Sunset Bay"],
  ["\u661F\u8F68", "Star Trails"],
  ["\u98CE\u4E2D\u82B1\u91CE", "Wildflower Meadow"],
  ["\u6D41\u91D1\u6C99\u4E18", "Golden Dunes"],
  ["\u9752\u74F7\u51B0\u88C2", "Celadon Glaze"],
  ["\u73BB\u7483\u96E8\u5E55", "Rain on Glass"],
  ["\u6D6E\u51B0\u7FA4\u5C9B", "Ice Floes"],
  ["\u7761\u83B2\u6C34\u5149", "Water Lilies"],
  ["\u9713\u8679\u6D77\u6E2F", "Neon Harbor"],
  ["\u7AF9\u6797", "Bamboo Grove"],
  ["\u6708\u4E0B\u4E91\u6D77", "Moonlit Clouds"]
];
export const artCount = artNames.length;
export function drawArtwork(canvas, index, dark) {
  const ctx = canvas.getContext("2d");
  if (!ctx || !canvas.width || !canvas.height) return;
  const style = (Math.trunc(index) % artCount + artCount) % artCount;
  const w = 1e3;
  const h = w * canvas.height / canvas.width;
  const tau = Math.PI * 2;
  ctx.save();
  ctx.setTransform(canvas.width / w, 0, 0, canvas.width / w, 0, 0);
  if (style >= palettes.length) {
    paintScene(ctx, style, dark, w, h);
    ctx.restore();
    return;
  }
  const [paper, sky, ink, shadow, gold, light] = palettes[style][dark ? 1 : 0];
  const base = ctx.createLinearGradient(0, 0, w * 0.3, h);
  [paper, sky, paper, sky, paper].forEach((c, i) => base.addColorStop(i / 4, c));
  ctx.fillStyle = base;
  ctx.fillRect(0, 0, w, h);
  function glow(c, x, y, r, color, opacity) {
    const g = c.createRadialGradient(x, y, 0, x, y, r);
    g.addColorStop(0, color);
    g.addColorStop(1, color + "00");
    c.fillStyle = g;
    c.globalAlpha = opacity;
    c.fillRect(x - r, y - r, 2 * r, 2 * r);
  }
  const bands = Math.max(3, Math.round(h / 570));
  const step = h / bands;
  for (let i = 0; i < bands; i++) {
    glow(ctx, i % 2 ? 150 : 850, (i + 0.35) * step, 550, ink, 0.47);
    glow(ctx, i % 2 ? 810 : 190, (i + 0.7) * step, 470, gold, dark ? 0.19 : 0.42);
  }
  if (style === 0) {
    for (let i = -1; i <= bands; i++) {
      ctx.save();
      ctx.translate(i % 2 ? w : 0, (i + 0.48) * step);
      ctx.scale(i % 2 ? -1 : 1, step / 520);
      const ribbon = ctx.createLinearGradient(0, 130, w, -180);
      ribbon.addColorStop(0, shadow);
      ribbon.addColorStop(0.36, ink);
      ribbon.addColorStop(0.63, light);
      ribbon.addColorStop(0.87, ink);
      ribbon.addColorStop(1, shadow);
      ctx.beginPath();
      ctx.moveTo(-50, 100);
      ctx.bezierCurveTo(340, -440, 610, 370, 1050, -230);
      ctx.lineTo(1050, 55);
      ctx.bezierCurveTo(580, 450, 370, -530, -50, 380);
      ctx.closePath();
      ctx.globalAlpha = dark ? 0.37 : 0.58;
      ctx.fillStyle = ribbon;
      ctx.fill();
      for (let j = 0; j <= 28; j++) {
        const t = j / 28;
        ctx.beginPath();
        ctx.moveTo(-50, 100 + 280 * t);
        ctx.bezierCurveTo(340 + 30 * t, -440 - 90 * t, 610 - 30 * t, 370 + 80 * t, 1050, -230 + 285 * t);
        ctx.strokeStyle = j % 7 ? light : j % 14 ? gold : light;
        ctx.globalAlpha = (j % 7 ? 0.25 : 0.75) * (dark ? 0.56 : 1);
        ctx.lineWidth = j % 7 ? 0.9 : 2.8;
        ctx.stroke();
      }
      ctx.restore();
    }
  } else if (style === 1) {
    for (let i = 0; i < bands; i++) {
      ctx.save();
      ctx.translate(i % 2 ? 1030 : -30, (i + 0.52) * step);
      ctx.scale(i % 2 ? -1 : 1, step / 600);
      for (let j = 0; j < 7; j++) {
        ctx.save();
        ctx.rotate((j - 3) * 0.245 + 0.09 * Math.sin(i * 2));
        const reach = 685 + 155 * Math.cos(j * 1.3 + i);
        const petal = ctx.createLinearGradient(0, -155, 60, 112);
        petal.addColorStop(0, light);
        petal.addColorStop(0.31, j % 2 ? ink : shadow);
        petal.addColorStop(0.78, j % 3 ? sky : gold);
        petal.addColorStop(1, paper);
        ctx.beginPath();
        ctx.moveTo(0, 0);
        ctx.bezierCurveTo(reach * 0.26, -90, reach * 0.77, -264, reach, -61);
        ctx.bezierCurveTo(reach * 0.88, 166, reach * 0.43, 134, 0, 0);
        ctx.globalAlpha = dark ? 0.33 : 0.54;
        ctx.fillStyle = petal;
        ctx.fill();
        ctx.strokeStyle = light;
        ctx.lineWidth = 1.5;
        ctx.stroke();
        ctx.restore();
      }
      ctx.restore();
    }
  } else if (style === 2) {
    for (let i = 0; i < bands; i++) {
      const y = step * (i + 0.38);
      const sunX = i % 2 ? 730 : 270;
      const radius = Math.min(88, step * 0.13);
      glow(ctx, sunX, y, radius * 2.7, gold, 0.48);
      ctx.beginPath();
      ctx.arc(sunX, y, radius, 0, tau);
      ctx.fillStyle = dark ? gold : light;
      ctx.globalAlpha = dark ? 0.54 : 0.88;
      ctx.fill();
      for (let j = 0; j < 4; j++) {
        const mid = y + step * (0.038 + 0.112 * j);
        const fog = ctx.createLinearGradient(0, mid - step * 0.13, 0, mid + step * 0.3);
        fog.addColorStop(0, j % 2 ? ink : shadow);
        fog.addColorStop(0.57, sky);
        fog.addColorStop(1, paper + "00");
        ctx.beginPath();
        for (let x = 0; x <= w; x += 2) {
          const p = x * 6e-3 + i * 2.1 + j * 1.76;
          const ridge = Math.sin(p) + 0.39 * Math.sin(p * 2.8) + 0.13 * Math.cos(p * 8.6) + 0.044 * Math.sin(p * 23) + 0.014 * Math.cos(p * 61);
          ctx.lineTo(x, mid + step * 0.089 * ridge);
        }
        ctx.lineTo(w, mid + step * 0.31);
        ctx.lineTo(0, mid + step * 0.31);
        ctx.closePath();
        ctx.globalAlpha = 0.45 + j * 0.1;
        ctx.fillStyle = fog;
        ctx.fill();
      }
    }
  } else {
    for (let i = 0; i < bands; i++) {
      ctx.save();
      ctx.translate(i % 2 ? 815 : 185, (i + 0.56) * step);
      ctx.rotate((i % 2 ? 1 : -1) * 0.39);
      ctx.scale(1, Math.min(0.85, step / 1050));
      for (let j = 0; j < 4; j++) {
        const r = 235 + 158 * j;
        const sheen = ctx.createLinearGradient(-r, 0, r, 0);
        sheen.addColorStop(0, shadow);
        sheen.addColorStop(0.28, ink);
        sheen.addColorStop(0.5, light);
        sheen.addColorStop(0.76, j % 2 ? shadow : gold);
        sheen.addColorStop(1, ink);
        ctx.beginPath();
        ctx.arc(0, 0, r, 0, tau);
        ctx.arc(0, 32, r - 100, tau, 0, true);
        ctx.closePath();
        ctx.globalAlpha = dark ? 0.29 : 0.52;
        ctx.fillStyle = sheen;
        ctx.fill("evenodd");
        for (const offset of [0, 9, 16]) {
          ctx.beginPath();
          ctx.arc(0, 0, r + offset, 0, tau);
          ctx.lineWidth = offset ? 1 : 3;
          ctx.strokeStyle = offset ? light : sheen;
          ctx.stroke();
        }
      }
      ctx.restore();
    }
  }
  ctx.restore();
}
function paintScene(c, style, dark, w, h) {
  const { cos, sin, PI, min, max } = Math;
  const tau = PI * 2;
  const unit = min(1, h / 630);
  const area = min(6, max(0.6, h / w));
  const horizon = min(h * 0.46, max(210, h * 0.23));
  let seed = style * 71993;
  function rand() {
    seed = Math.imul(seed, 1664525) + 1013904223 >>> 0;
    return seed / 4294967296;
  }
  const between = (lo, hi) => lo + (hi - lo) * rand();
  const tone = (day, night) => dark ? night : day;
  function gradient(y, end, ...colors) {
    const g = c.createLinearGradient(0, y, 0, end);
    colors.forEach((v, i) => g.addColorStop(i / (colors.length - 1), v));
    return g;
  }
  function wash(...colors) {
    c.fillStyle = gradient(0, h, ...colors);
    c.globalAlpha = 1;
    c.fillRect(0, 0, w, h);
  }
  function mist(x, y, r, color, alpha) {
    const g = c.createRadialGradient(x, y, 0, x, y, r);
    g.addColorStop(0, color);
    g.addColorStop(1, color + "00");
    c.globalAlpha = alpha;
    c.fillStyle = g;
    c.fillRect(x - r, y - r, r * 2, r * 2);
  }
  function fill(color, alpha) {
    c.globalAlpha = alpha;
    c.fillStyle = color;
    c.fill();
  }
  function stroke(color, alpha, width) {
    c.globalAlpha = alpha;
    c.strokeStyle = color;
    c.lineWidth = width;
    c.stroke();
  }
  function ellipse(x, y, rx, ry, color, alpha, angle = 0) {
    c.beginPath();
    c.ellipse(x, y, rx, ry, angle, 0, tau);
    fill(color, alpha);
  }
  function line(x, y, dx, dy, color, alpha, width) {
    c.beginPath();
    c.moveTo(x, y);
    c.lineTo(x + dx, y + dy);
    stroke(color, alpha, width);
  }
  function stars(limit) {
    for (let i = 0; i < 220 * area; i++) {
      const x = rand() * w, y = rand() * limit, r = between(0.5, 2.1);
      ellipse(x, y, r, r, "#fffbe6", between(0.24, 0.88));
      if (i % 17 === 0) {
        line(x - r * 3, y, r * 6, 0, "#fffdec", 0.66, 1);
        line(x, y - r * 5, 0, r * 10, "#fffdec", 0.64, 0.8);
      }
    }
  }
  function moon(x, y, r, color) {
    mist(x, y, r * 3.8, color, 0.48);
    ellipse(x, y, r, r, gradient(y - r, y + r, "#fffbdd", color), dark ? 0.77 : 0.99);
  }
  function water(y, sun, color, reflection) {
    c.fillStyle = gradient(y, h, color + "66", color + "08");
    c.globalAlpha = 1;
    c.fillRect(0, y, w, h - y);
    for (let i = 0; i < area * 340; i++) {
      const t = rand(), width = between(2, 15) + t * 38;
      const x = i % 3 ? rand() * w : sun + (rand() + rand() - 1) * (80 + 310 * t);
      line(x - width / 2, y + t * (h - y), width, 0, i % 3 ? "#fffffb" : reflection, between(0.07, 0.47), between(0.6, 2.8));
    }
  }
  if (style === 4) {
    wash(tone("#a5bfde", "#111c44"), tone("#bee9e5", "#104055"), tone("#eeeafb", "#202654"));
    stars(horizon);
    for (let i = 0; i < 3; i++) {
      const hue = ["#76ffc5", "#b4aeff", "#4ce6f8"][i];
      const depth = min(450, horizon * 0.84);
      const phase = i * 2.1;
      const edge = (x) => horizon * (0.42 + i * 0.14) + depth * (0.18 * sin(x * 6e-3 + phase) + 0.07 * cos(x * 0.011 - phase));
      c.beginPath();
      for (let x = 0; x <= w; x += 4) c.lineTo(x, edge(x));
      for (let x = w; x >= 0; x -= 4) c.lineTo(x + depth * 0.15, edge(x) - depth * 0.65);
      fill(gradient(horizon * 0.03, horizon * 0.82, hue + "00", hue + "22", hue + "99"), 0.66);
      for (let x = 0; x <= w; x += 3) {
        const y = edge(x), dy = depth * between(0.29, 0.81);
        line(x, y, dy * 0.18, -dy, gradient(y - dy, y, hue + "00", hue), between(0.05, 0.32), 2.6);
      }
    }
    const coast = tone("#6386b1", "#09182c");
    for (let i = 0; i < 3; i++) {
      c.beginPath();
      for (let x = 0; x <= w; x += 5) {
        const p = x * 0.018 + i * 2;
        const rise = Math.abs(x / w - 0.54) * 0.48 + 0.045 * sin(p) + 0.02 * cos(p * 2.1) + 0.014 * rand();
        c.lineTo(x, horizon * (0.88 + i * 0.06 - rise));
      }
      c.lineTo(w, horizon);
      c.lineTo(0, horizon);
      fill(coast, 0.4 + i * 0.17);
    }
    water(horizon, 480, tone("#86cbd8", "#126874"), "#b6ffff");
    for (let i = 0; i < 14 * area; i++) {
      const x = rand() * w, y = between(horizon, h);
      ellipse(x, y, between(40, 180), between(2, 14), coast, 0.42);
    }
  } else if (style === 5) {
    const pink = tone("#ffadb0", "#883c64"), warm = tone("#ffd68a", "#e67352");
    wash(tone("#d5cef6", "#32264d"), pink, tone("#92d9e5", "#265172"), tone("#c3edf1", "#183453"));
    mist(710, horizon, 530, warm, 0.8);
    moon(710, horizon * 0.76, min(102, horizon * 0.28), "#ffd092");
    for (let i = 0; i < 24; i++) {
      const x = rand() * w, y = horizon * rand();
      ellipse(x, y, between(30, 220), between(0.5, 5), "#fff6df", between(0.08, 0.34), -0.035);
    }
    water(horizon, 710, tone("#98d2dd", "#242d57"), "#fff1ab");
    for (let i = 0; i < 6 * area; i++) {
      const y = between(horizon, h);
      c.beginPath();
      c.moveTo(-10, y);
      c.bezierCurveTo(300, y - 88, 720, y + 74, 1030, y - 98);
      c.lineTo(1030, y + 180);
      c.lineTo(-10, y + 180);
      fill(gradient(y - 90, y + 160, tone("#bbecff", "#4490ab"), "#ffffff00"), 0.46);
      stroke("#fff3df", 0.45, 1.4);
    }
    for (let i = 0; i < 9; i++) {
      const x = between(64, 455), y = between(0.26, 0.78) * horizon, r = between(6, 17);
      c.beginPath();
      c.moveTo(x - r, y - 4);
      c.quadraticCurveTo(x - 4, y - 6, x, y);
      c.quadraticCurveTo(x + 4, y - 9, x + r, y - 10);
      stroke(tone("#8d596f", "#fee0cb"), 0.69, 1.6);
    }
  } else if (style === 6) {
    wash(tone("#a4bde7", "#0b1231"), tone("#e7d7f8", "#35224e"), tone("#c0e8f7", "#123552"));
    stars(h);
    const x = 670, y = min(h * 0.25, 540);
    mist(x, y, 580, tone("#ffeede", "#8479fa"), 0.42);
    for (let i = 0; i < 420 * area; i++) {
      const r = between(18, Math.hypot(700, h - y)), start = rand() * tau, arc = between(0.07, 1.6);
      c.beginPath();
      c.arc(x, y, r, start, start + arc);
      stroke(i % 5 ? "#ebfcff" : "#ffda9a", between(0.17, 0.85), between(0.6, 2));
      if (i % 6 === 0) ellipse(x + r * cos(start), y + r * sin(start), 2, 2, "#ffffff", 0.91);
    }
  } else if (style === 7) {
    wash(tone("#fef2d9", "#38294b"), tone("#cde6d3", "#21444c"), tone("#acd7c1", "#102e36"));
    const stem = tone("#598f71", "#6bba8d");
    for (let i = 0; i < 29 * area; i++) {
      const x = rand() * w, y = rand() * h;
      mist(x, y, between(72, 150), i % 2 ? "#facb68" : "#fff4c2", dark ? 0.08 : 0.3);
    }
    for (let i = 0; i < 135 * area; i++) {
      const x = rand() * w, y = rand() * h, r = between(6, 31), wind = 60 * sin(y * 8e-3) + 50;
      c.beginPath();
      c.moveTo(x, y);
      c.quadraticCurveTo(x + wind, y + r * 3, x + wind * 0.5, y + r * 10);
      stroke(stem, 0.47, r * 0.058);
      ellipse(x + wind * 0.66, y + r * 4, r * 0.35, r * 1.32, stem, 0.4, 0.83);
      const petal = ["#f98785", "#faf7ec", "#f2bc5e", "#d2adfb"][i % 4];
      for (let j = 0; j < 6; j++) {
        const a = j * tau / 6 + i;
        ellipse(x + r * 0.57 * cos(a), y + r * 0.4 * sin(a), r * 0.52, r * 0.31, petal, dark ? 0.48 : 0.78, a);
      }
      ellipse(x, y, r * 0.26, r * 0.19, "#a85e38", 0.82);
      ellipse(x - r * 0.06, y - r * 0.09, r * 0.14, r * 0.09, "#ffd863", 0.92);
    }
  } else if (style === 8) {
    const sand = tone("#ffc381", "#975637"), rose = tone("#da8c7d", "#743d50");
    wash(tone("#e3def8", "#32264c"), tone("#ffe6c2", "#4d3043"), sand);
    moon(323, horizon * 0.5, min(95, horizon * 0.31), "#ffefb6");
    const n = max(4, Math.round(h / 198)), step = h / n;
    for (let i = 0; i < n; i++) {
      const y = (i + 1) * step, a = between(0, tau);
      for (let j = 0; j < 10; j++) {
        c.beginPath();
        for (let x = 0; x <= w; x += 5) {
          const t = x * 4e-3 + a;
          c.lineTo(x, y + step * (0.44 * sin(t) + 0.15 * cos(2 * t) + 0.033 * j + 0.02 * j * sin(t)));
        }
        if (j === 0) {
          c.lineTo(w, h + step);
          c.lineTo(0, h + step);
          fill(gradient(y - step * 0.52, y + step * 0.75, i % 2 ? rose : sand, tone("#ffedbc", "#66415b"), i % 2 ? sand : rose), 1);
        } else stroke("#fff0ce", 0.45 / j ** 0.65, j === 1 ? 2.1 : 1);
      }
    }
  } else if (style === 9 || style === 11) {
    const ice = style === 11;
    const ink = ice ? tone("#557ca6", "#1c5077") : tone("#498788", "#478885");
    const pearl = ice ? "#ecffff" : "#ebffea";
    wash(tone("#d6efea", "#123f46"), ink, tone("#afddd8", "#152b46"));
    const pitch = ice ? 162 : 106;
    const site = (x, y) => ({ x: (x + rand() * 0.86) * pitch, y: (y + rand() * 0.86) * pitch });
    const grid = Array.from({ length: Math.ceil(h / pitch) + 6 }, (_, j) => Array.from({ length: Math.ceil(w / pitch) + 6 }, (_2, i) => site(i - 3, j - 3)));
    for (let j = 2; j < grid.length - 2; j++) for (let i = 2; i < grid[j].length - 2; i++) {
      const p = grid[j][i], r = pitch * 1.6;
      let pts = [[-r, -r], [r, -r], [r, r], [-r, r]];
      for (let a = j - 2; a <= j + 2; a++) for (let b = i - 2; b <= i + 2; b++) {
        const q = grid[a][b], dx = q.x - p.x, dy = q.y - p.y;
        if (p === q) continue;
        const side = ([x, y]) => x * dx + y * dy - (dx * dx + dy * dy) * 0.5;
        const cut = [];
        for (let k = 0; k < pts.length; k++) {
          const v = pts[k], u = pts[(k + 1) % pts.length], f = side(v), g = side(u);
          if (f <= 0) cut.push(v);
          if (f > 0 !== g > 0) cut.push([v[0] + (u[0] - v[0]) * f / (f - g), v[1] + (u[1] - v[1]) * f / (f - g)]);
        }
        pts = cut;
      }
      const scale = ice ? between(0.52, 0.95) : 1;
      const cell = (drop) => {
        c.beginPath();
        for (const [x, y] of pts) c.lineTo(p.x + x * scale, p.y + y * scale + drop);
        c.closePath();
      };
      if (ice) {
        cell(11);
        fill("#60c4ce", 0.53);
      }
      cell(0);
      fill(
        gradient(p.y - pitch * 0.6, p.y + pitch * 0.55, pearl, ice ? "#83c7fa" : "#92d2ad"),
        (dark ? 0.35 : 0.85) * between(0.52, 1)
      );
      stroke(ice ? pearl : ink, ice ? 0.47 : 0.55, ice ? 2 : 1.7);
      if (!ice) {
        cell(2);
        stroke(pearl, 0.5, 0.76);
      }
    }
  } else if (style === 10) {
    wash(tone("#b7d5e7", "#15273b"), tone("#dddaec", "#342a4a"), tone("#94bad7", "#101e31"));
    for (let i = 0; i < 60 * area; i++) {
      const x = rand() * w, y = rand() * h, r = between(8, 77);
      const hue = ["#fffced", "#6bc7ff", "#ffa575", "#fe6681"][i % 4];
      mist(x, y, r * 2, hue, 0.25);
      ellipse(x, y, r, r, hue, dark ? 0.14 : 0.29);
      stroke(hue, 0.32, 1.1);
    }
    for (let i = 0; i < 240 * area; i++) {
      const x = rand() * w, y = rand() * h, l = between(12, 98);
      line(x, y, -l * 0.28, l, "#d8f0ff", 0.36, 1.3);
      const r = between(2, 11);
      ellipse(x, y, r * 0.82, r * 1.15, gradient(y - r, y + r, "#1f4866", "#f4fdff"), 0.45, 0.31);
      ellipse(x - r * 0.25, y - r * 0.67, r * 0.32, r * 0.19, "#ffffff", 0.8, -0.4);
    }
  } else if (style === 12) {
    wash(tone("#9ad7d2", "#174754"), tone("#cfcdea", "#38375f"), tone("#9bc7da", "#193d53"));
    const brush = ["#c0dff4", "#68acb8", "#feebbf", "#deade3", "#a4e8c5"];
    for (let i = 0; i < 1500 * area; i++) {
      ellipse(rand() * w, rand() * h, between(5, 54), between(1, 7), brush[i % 5], between(0.08, 0.31), between(-0.16, 0.16));
    }
    for (let i = 0; i < 15 * area; i++) {
      const x = rand() * w, y = rand() * h, r = between(34, 97);
      ellipse(x + 4, y + 8, r, r * 0.48, "#0d434c", 0.29);
      c.beginPath();
      c.moveTo(x, y);
      c.ellipse(x, y, r, r * 0.46, -0.19, 0.33, tau);
      fill(gradient(y - r * 0.46, y + r * 0.46, "#a4c885", "#197767"), 0.82);
      stroke("#def6a0", 0.75, 1.4);
      if (i % 3 === 0) {
        for (let j = 0; j < 9; j++) {
          const a = (j - 4) * 0.36;
          ellipse(x + sin(a) * r * 0.31, y - cos(a) * r * 0.29, r * 0.125, r * 0.36, j % 2 ? "#f5a8c6" : "#ffebec", dark ? 0.62 : 0.92, a);
        }
        ellipse(x, y, r * 0.15, r * 0.065, "#ffd470", 0.9);
      }
    }
  } else if (style === 13) {
    wash(tone("#aeaee9", "#141735"), tone("#f7bfcf", "#4d2851"), tone("#92c1ef", "#102c4a"));
    moon(653, horizon * 0.48, min(115, horizon * 0.42), "#ff73a1");
    water(horizon, 650, tone("#8cafe2", "#131938"), "#ffcff5");
    for (let layer = 0; layer < 3; layer++) {
      for (let x = -10; x < w; ) {
        const width = between(18, 61);
        const height = (0.14 + 0.54 * Math.abs(x / w - 0.65) + 0.25 * rand()) * min(490, horizon) * (0.99 - layer * 0.18);
        const y = horizon - height;
        const hue = rand() < 0.5 ? "#38f2ff" : "#ff649d";
        c.globalAlpha = 0.9;
        c.fillStyle = gradient(y, horizon, tone("#7a7ebb", "#10152f"), tone("#b1c2e8", "#343961"));
        c.fillRect(x, y, width, height);
        line(x, y, width, 0, hue, 0.83, 2.2);
        if (rand() < 0.4) line(x + 3, y, 0, height, hue, 0.85, 1.6);
        for (let a = x + 6; a < x + width - 4; a += 8) for (let b = y + 9; b < horizon - 5; b += 10) {
          if (rand() < 0.42) line(a, b, 3, 0, rand() < 0.5 ? hue : "#ffe9ad", 0.72, 2);
        }
        if (layer === 2) {
          const end = between(horizon + 60, h);
          line(x + width * 0.5, horizon, 0, end - horizon, gradient(horizon, end, hue, hue + "00"), 0.29, width * 0.66);
          for (let i = 0; i < 32; i++) line(x + rand() * width, between(horizon, end), between(3, 18), 0, hue, 0.47, 1.4);
        }
        x += width + between(1, 6);
      }
    }
  } else if (style === 14) {
    wash(tone("#faf8d8", "#122f34"), tone("#cbe8c8", "#224c40"), tone("#aed8be", "#172d36"));
    for (let i = 0; i < 12; i++) {
      const x = rand() * w, slope = between(-0.17, 0.17), r = between(7, 24);
      const trunk = tone("#448e69", "#0a2224");
      line(x, 0, h * slope, h, trunk, 0.28 + i * 0.044, r);
      line(x - r * 0.28, 0, h * slope, h, "#d1ec92", 0.27, r * 0.16);
      for (let y = between(10, 180); y < h; y += between(156, 298)) {
        const left = x + slope * y, side = rand() < 0.5 ? -1 : 1;
        line(left - r * 0.62, y, r * 1.24, 0, trunk, 0.88, 6);
        line(left - r * 0.61, y - 4, r * 1.22, 0, "#e8efa9", 0.55, 2);
        c.beginPath();
        c.moveTo(left, y);
        c.quadraticCurveTo(left + side * 68, y - 94, left + side * 203, y - 104);
        stroke(trunk, 0.64, 2.6);
        for (let j = 0; j < 9; j++) {
          const angle = between(-1.33, 1.04), reach = between(35, 123);
          const a = left + side * (46 + j * 15), b = y - 62 - j * 4.5;
          c.beginPath();
          c.moveTo(a, b);
          c.quadraticCurveTo(a + side * reach * 0.5, b - 24, a + side * cos(angle) * reach, b + sin(angle) * reach);
          c.quadraticCurveTo(a + side * reach * 0.47, b + 9, a, b);
          fill(j % 3 ? trunk : tone("#82a960", "#5a8657"), between(0.4, 0.9));
        }
      }
    }
  } else {
    wash(tone("#b8c9f7", "#10182d"), tone("#f3d5eb", "#4f385e"), tone("#c0d9fb", "#203e6c"));
    stars(h * 0.72);
    moon(700, horizon * 0.54, 102 * unit, "#fce8bf");
    const rows = max(2, Math.ceil(h / 225));
    for (let i = 0; i < rows; i++) {
      const y = (1.36 + i) * h / rows;
      const phase = i * 2.33;
      const edge = tone("#fff8ec", "#ac9fc9");
      const body = tone("#c0d4fb", "#283961");
      const crest = (x) => y + sin(x * 6e-3 + phase) * 68 + cos(x * 0.019 + phase) * 31;
      for (let j = 0; j < 27; j++) {
        const x = rand() * w;
        mist(x, crest(x), between(46, 146), edge, 0.25);
      }
      c.beginPath();
      c.moveTo(-130, y);
      for (let x = -130; x < 1100; ) {
        const next = x + between(36, 122);
        const ridge = min(crest(x), crest(next)) - between(6, 49);
        c.bezierCurveTo(x + 4, ridge, next - 14, ridge, next, crest(next));
        x = next;
      }
      c.lineTo(1200, y + 270);
      c.lineTo(-130, y + 270);
      fill(gradient(y - 125, y + 260, edge, body, body + "00"), 0.88);
      c.save();
      c.clip();
      for (let j = 0; j < 50; j++) {
        const x = rand() * w;
        mist(x, crest(x) + between(15, 96), between(42, 132), j % 3 ? body : edge, 0.38);
      }
      c.restore();
    }
  }
}
