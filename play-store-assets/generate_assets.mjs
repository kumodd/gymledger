import fs from "node:fs";
import path from "node:path";
import { execFileSync } from "node:child_process";

const ROOT = "/Users/cdse/Desktop/Gym Ledger/play-store-assets";
const FONT_DIR = "/Users/cdse/Desktop/Gym Ledger/android/app/src/main/res/font";
const TMP_DIR = path.join(ROOT, ".tmp-html");
const CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";

// Clean stale PNG directories so no old dark/renamed slides remain
for (const d of ["icon", "feature-graphic", "phone", "tablet-7in", "tablet-10in"]) {
  fs.rmSync(path.join(ROOT, d), { recursive: true, force: true });
  fs.mkdirSync(path.join(ROOT, d), { recursive: true });
}
fs.mkdirSync(TMP_DIR, { recursive: true });

function dataUrlFont(fileName) {
  const b64 = fs.readFileSync(path.join(FONT_DIR, fileName)).toString("base64");
  return `data:font/ttf;base64,${b64}`;
}

function dataUrlPng(relPath) {
  const b64 = fs.readFileSync(path.join(ROOT, relPath)).toString("base64");
  return `data:image/png;base64,${b64}`;
}

const FONT_CSS = `
@font-face { font-family: 'Outfit'; font-weight: 600; src: url('${dataUrlFont("outfit_600.ttf")}') format('truetype'); }
@font-face { font-family: 'Outfit'; font-weight: 700; src: url('${dataUrlFont("outfit_700.ttf")}') format('truetype'); }
@font-face { font-family: 'Outfit'; font-weight: 800; src: url('${dataUrlFont("outfit_800.ttf")}') format('truetype'); }
@font-face { font-family: 'Plus Jakarta Sans'; font-weight: 400; src: url('${dataUrlFont("plus_jakarta_sans_400.ttf")}') format('truetype'); }
@font-face { font-family: 'Plus Jakarta Sans'; font-weight: 500; src: url('${dataUrlFont("plus_jakarta_sans_500.ttf")}') format('truetype'); }
@font-face { font-family: 'Plus Jakarta Sans'; font-weight: 600; src: url('${dataUrlFont("plus_jakarta_sans_600.ttf")}') format('truetype'); }
@font-face { font-family: 'JetBrains Mono'; font-weight: 500; src: url('${dataUrlFont("jetbrains_mono_500.ttf")}') format('truetype'); }
@font-face { font-family: 'JetBrains Mono'; font-weight: 700; src: url('${dataUrlFont("jetbrains_mono_700.ttf")}') format('truetype'); }
`;

const ICON_SVG = (size, fill = "#FFFFFF") => `
<svg width="${size}" height="${size}" viewBox="0 0 108 108" xmlns="http://www.w3.org/2000/svg">
  <g transform="translate(8.1 8.1) scale(0.85)">
    <path fill="${fill}" d="M24,42h8v24h-8zM76,42h8v24h-8zM34,34h9v40h-9zM65,34h9v40h-9zM43,50h22v8h-22z"/>
  </g>
</svg>`;

function renderHtml(htmlName, outPng, width, height, html) {
  const htmlPath = path.join(TMP_DIR, htmlName);
  fs.writeFileSync(htmlPath, html, "utf8");
  fs.mkdirSync(path.dirname(outPng), { recursive: true });
  execFileSync(
    CHROME,
    [
      "--headless=new",
      "--disable-gpu",
      "--hide-scrollbars",
      "--no-first-run",
      "--no-default-browser-check",
      "--disable-extensions",
      "--force-device-scale-factor=1",
      `--window-size=${width},${height}`,
      `--screenshot=${outPng}`,
      `file://${htmlPath}`,
    ],
    { stdio: "pipe" }
  );
  console.log(`Rendered ${width}x${height} -> ${path.relative(ROOT, outPng)}`);
}

// 1. APP ICON (512x512 opaque PNG — sapphire gradient + pure white barbell mark)
renderHtml(
  "icon.html",
  path.join(ROOT, "icon/app-icon-512x512.png"),
  512,
  512,
  `<!doctype html><html><head><meta charset="utf-8"><style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body { width: 512px; height: 512px; overflow: hidden; }
    .bg {
      width: 512px; height: 512px;
      background:
        radial-gradient(circle at 30% 18%, rgba(186,230,253,0.42) 0%, rgba(14,165,233,0) 52%),
        linear-gradient(155deg, #0EA5E9 0%, #0369A1 55%, #075985 100%);
      display: flex; align-items: center; justify-content: center;
    }
    .ring {
      width: 392px; height: 392px; border-radius: 96px;
      background: rgba(255,255,255,0.12);
      border: 2.5px solid rgba(255,255,255,0.34);
      display: flex; align-items: center; justify-content: center;
      box-shadow: inset 0 2px 24px rgba(255,255,255,0.22), 0 24px 56px rgba(7,89,133,0.45);
    }
  </style></head><body><div class="bg"><div class="ring">${ICON_SVG(348, "#FFFFFF")}</div></div></body></html>`
);

// 2. FEATURE GRAPHIC (1024x500 Light Daylight Studio)
renderHtml(
  "feature.html",
  path.join(ROOT, "feature-graphic/feature-graphic-1024x500.png"),
  1024,
  500,
  `<!doctype html><html><head><meta charset="utf-8"><style>
    ${FONT_CSS}
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body { width: 1024px; height: 500px; overflow: hidden; background: #F4F7FB; font-family: 'Plus Jakarta Sans', sans-serif; color: #0F172A; }
    .canvas {
      width: 1024px; height: 500px; position: relative; overflow: hidden;
      background:
        radial-gradient(circle at 80% 18%, rgba(14,165,233,0.18) 0%, rgba(244,247,251,0) 48%),
        radial-gradient(circle at 12% 88%, rgba(16,185,129,0.14) 0%, rgba(244,247,251,0) 46%),
        linear-gradient(135deg, #FFFFFF 0%, #F4F7FB 58%, #EBF2FA 100%);
      display: flex; align-items: center; justify-content: space-between; padding: 42px 50px;
    }
    .grid {
      position: absolute; inset: 0;
      background-image: linear-gradient(rgba(15,23,42,0.04) 1px, transparent 1px),
                        linear-gradient(90deg, rgba(15,23,42,0.04) 1px, transparent 1px);
      background-size: 36px 36px; pointer-events: none;
    }
    .left { position: relative; z-index: 2; width: 510px; display: flex; flex-direction: column; gap: 16px; }
    .brand { display: flex; align-items: center; gap: 14px; }
    .icon-box {
      width: 58px; height: 58px; border-radius: 16px;
      background: linear-gradient(155deg, #0EA5E9, #0369A1);
      display: flex; align-items: center; justify-content: center;
      box-shadow: 0 10px 24px rgba(3,105,161,0.28);
    }
    .brand-name { font-family: 'Outfit', sans-serif; font-size: 30px; font-weight: 800; color: #0F172A; letter-spacing: -0.02em; }
    h1 {
      font-family: 'Outfit', sans-serif; font-size: 46px; font-weight: 800;
      line-height: 1.06; letter-spacing: -0.03em; color: #0F172A;
    }
    h1 span { color: #0369A1; }
    .sub { font-size: 18px; line-height: 1.42; color: #475569; max-width: 470px; font-weight: 500; }
    .pills { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 2px; }
    .pill {
      font-family: 'JetBrains Mono', monospace; font-size: 12px; font-weight: 700;
      padding: 7px 12px; border-radius: 999px;
      background: #FFFFFF; border: 1.5px solid #CBD5E1; color: #0F172A;
      box-shadow: 0 2px 8px rgba(15,23,42,0.06);
    }
    .pill.green { background: #ECFDF5; border-color: #6EE7B7; color: #047857; }
    .pill.blue { background: #E0F2FE; border-color: #7DD3FC; color: #0369A1; }
    .right { position: relative; z-index: 2; width: 410px; height: 460px; }
    .phone {
      position: absolute; width: 222px; border-radius: 28px; padding: 7px;
      background: #0F172A;
      box-shadow: 0 24px 56px rgba(15,23,42,0.22);
    }
    .phone img { width: 100%; border-radius: 22px; display: block; }
    .phone-back { right: 0; top: 34px; transform: rotate(6deg); }
    .phone-front { left: 8px; top: 8px; transform: rotate(-4deg); z-index: 3; }
  </style></head><body>
    <div class="canvas">
      <div class="grid"></div>
      <div class="left">
        <div class="brand">
          <div class="icon-box">${ICON_SVG(44, "#FFFFFF")}</div>
          <div class="brand-name">GymLedger</div>
        </div>
        <h1>Offline <span>Gym Workout</span><br/>&amp; Body Tracker</h1>
        <p class="sub">Log sets &amp; reps, time rest, browse 110+ exercises, and track weight &amp; BMI — zero accounts required.</p>
        <div class="pills">
          <span class="pill blue">LOG SETS &amp; REPS</span>
          <span class="pill">110+ EXERCISES</span>
          <span class="pill">BODY &amp; REPORTS</span>
          <span class="pill green">100% OFFLINE</span>
        </div>
      </div>
      <div class="right">
        <div class="phone phone-back"><img src="${dataUrlPng("raw-captures/phone/05-body-reports.png")}"/></div>
        <div class="phone phone-front"><img src="${dataUrlPng("raw-captures/phone/02-active-workout.png")}"/></div>
      </div>
    </div>
  </body></html>`
);

// 3. PHONE SCREENSHOTS (1080x1920, 6 Light slides — lead with Active Workout!)
const PHONE_SLIDES = [
  { raw: "02-active-workout.png", out: "01-active-workout.png", eyebrow: "GYM WORKOUT LOGGER", title: "Log Gym Sets<br/><span>&amp; Rest Timer.</span>", sub: "Tap-to-complete sets, overload hints &amp; instant rest countdown.", accent: "#059669" },
  { raw: "01-dashboard.png", out: "02-dashboard.png", eyebrow: "100% OFFLINE APP", title: "Today's Routine.<br/><span>Zero Login.</span>", sub: "Instant launch with today's plan, weekly streak &amp; recent PRs.", accent: "#0369A1" },
  { raw: "03-exercise-library.png", out: "03-exercise-library.png", eyebrow: "ORGANIZED LIBRARY", title: "110+ Exercises<br/><span>With Filters.</span>", sub: "Muscle accordions, HD video filter &amp; saved search state.", accent: "#0369A1" },
  { raw: "04-exercise-detail.png", out: "04-exercise-detail.png", eyebrow: "BEGINNER GUIDES", title: "Step-by-Step<br/><span>Form Demos.</span>", sub: "69 HD exercise videos plus offline animated form guides.", accent: "#B45309" },
  { raw: "05-body-reports.png", out: "05-body-reports.png", eyebrow: "BODY &amp; REPORTS", title: "Weight, BMI &amp;<br/><span>Period Reports.</span>", sub: "Daily, weekly, monthly, quarterly &amp; yearly summaries on-device.", accent: "#0369A1" },
  { raw: "06-themes-settings.png", out: "06-themes-settings.png", eyebrow: "PRIVATE &amp; CUSTOM", title: "Light &amp; Dark Themes.<br/><span>Local Backup.</span>", sub: "6 curated palettes plus one-tap JSON &amp; CSV data export.", accent: "#6D28D9" },
];

for (const slide of PHONE_SLIDES) {
  renderHtml(
    `phone-${slide.out}.html`,
    path.join(ROOT, `phone/${slide.out}`),
    1080,
    1920,
    `<!doctype html><html><head><meta charset="utf-8"><style>
      ${FONT_CSS}
      * { box-sizing: border-box; margin: 0; padding: 0; }
      html, body { width: 1080px; height: 1920px; overflow: hidden; background: #F4F7FB; font-family: 'Plus Jakarta Sans', sans-serif; color: #0F172A; }
      .stage {
        width: 1080px; height: 1920px; padding: 80px 72px 0 72px; position: relative;
        display: flex; flex-direction: column; align-items: center;
        background:
          radial-gradient(circle at 50% 6%, ${slide.accent}22 0%, rgba(244,247,251,0) 48%),
          linear-gradient(180deg, #FFFFFF 0%, #F4F7FB 55%, #EBF2FA 100%);
      }
      .eyebrow {
        font-family: 'JetBrains Mono', monospace; font-size: 20px; font-weight: 700;
        letter-spacing: 0.14em; color: ${slide.accent};
        padding: 10px 22px; border-radius: 999px;
        background: #FFFFFF; border: 1.5px solid ${slide.accent}45;
        box-shadow: 0 4px 12px rgba(15,23,42,0.05);
        margin-bottom: 26px;
      }
      h1 {
        font-family: 'Outfit', sans-serif; font-size: 80px; font-weight: 800;
        line-height: 1.04; letter-spacing: -0.03em; text-align: center; color: #0F172A;
        margin-bottom: 20px;
      }
      h1 span { color: ${slide.accent}; }
      .sub {
        font-size: 30px; line-height: 1.38; color: #475569; text-align: center;
        max-width: 820px; margin-bottom: 46px; font-weight: 500;
      }
      .device {
        width: 720px; padding: 18px 18px 0 18px; border-radius: 62px 62px 0 0;
        background: linear-gradient(160deg, #1E293B 0%, #0F172A 100%);
        box-shadow: 0 -8px 70px rgba(15,23,42,0.22);
        flex: 1; overflow: hidden;
      }
      .device img { width: 100%; border-radius: 46px 46px 0 0; display: block; }
    </style></head><body>
      <div class="stage">
        <div class="eyebrow">${slide.eyebrow}</div>
        <h1>${slide.title}</h1>
        <p class="sub">${slide.sub}</p>
        <div class="device"><img src="${dataUrlPng(`raw-captures/phone/${slide.raw}`)}"/></div>
      </div>
    </body></html>`
  );
}

// 4. 7-INCH TABLET SCREENSHOTS (1200x1920, 4 Light slides)
const TAB7_SLIDES = [
  { raw: "02-active-workout.png", out: "01-active-workout.png", eyebrow: "GYM WORKOUT LOGGER", title: "Log Sets &amp; Rest Timer", sub: "Clear numbers, overload hints &amp; live countdown built for tablets.", accent: "#059669" },
  { raw: "01-dashboard.png", out: "02-dashboard.png", eyebrow: "ADAPTIVE TABLET UI", title: "Today's Plan. Zero Login.", sub: "Navigation rail keeps routines, history &amp; reports one tap away.", accent: "#0369A1" },
  { raw: "03-exercise-library.png", out: "03-exercise-library.png", eyebrow: "110+ EXERCISES", title: "Organized With Filters", sub: "Muscle accordions, HD video tags &amp; persistent search state.", accent: "#0369A1" },
  { raw: "05-body-reports.png", out: "04-body-reports.png", eyebrow: "BODY &amp; REPORTS", title: "Daily to Yearly Reports", sub: "Track body weight, BMI, volume bars &amp; PRs privately on-device.", accent: "#B45309" },
];

for (const slide of TAB7_SLIDES) {
  renderHtml(
    `tab7-${slide.out}.html`,
    path.join(ROOT, `tablet-7in/${slide.out}`),
    1200,
    1920,
    `<!doctype html><html><head><meta charset="utf-8"><style>
      ${FONT_CSS}
      * { box-sizing: border-box; margin: 0; padding: 0; }
      html, body { width: 1200px; height: 1920px; overflow: hidden; background: #F4F7FB; font-family: 'Plus Jakarta Sans', sans-serif; color: #0F172A; }
      .stage {
        width: 1200px; height: 1920px; padding: 76px 64px 68px 64px;
        display: flex; flex-direction: column; align-items: center;
        background:
          radial-gradient(circle at 50% 6%, ${slide.accent}20 0%, rgba(244,247,251,0) 45%),
          linear-gradient(180deg, #FFFFFF 0%, #F4F7FB 58%, #EBF2FA 100%);
      }
      .eyebrow {
        font-family: 'JetBrains Mono', monospace; font-size: 20px; font-weight: 700;
        letter-spacing: 0.14em; color: ${slide.accent};
        padding: 10px 22px; border-radius: 999px;
        background: #FFFFFF; border: 1.5px solid ${slide.accent}45;
        margin-bottom: 24px;
      }
      h1 {
        font-family: 'Outfit', sans-serif; font-size: 74px; font-weight: 800;
        line-height: 1.05; letter-spacing: -0.03em; text-align: center; color: #0F172A;
        margin-bottom: 18px;
      }
      .sub { font-size: 29px; color: #475569; text-align: center; max-width: 920px; margin-bottom: 42px; font-weight: 500; }
      .tablet {
        width: 960px; padding: 20px; border-radius: 40px;
        background: #0F172A;
        box-shadow: 0 32px 76px rgba(15,23,42,0.22);
        overflow: hidden;
      }
      .tablet img { width: 100%; border-radius: 22px; display: block; }
    </style></head><body>
      <div class="stage">
        <div class="eyebrow">${slide.eyebrow}</div>
        <h1>${slide.title}</h1>
        <p class="sub">${slide.sub}</p>
        <div class="tablet"><img src="${dataUrlPng(`raw-captures/tablet-7in/${slide.raw}`)}"/></div>
      </div>
    </body></html>`
  );
}

// 5. 10-INCH TABLET SCREENSHOTS (2560x1600 landscape Light slides)
const TAB10_SLIDES = [
  { raw: "02-active-workout.png", out: "01-active-workout.png", eyebrow: "GYM WORKOUT LOGGER", title: "Log Sets.<br/><span>Rest Smarter.</span>", sub: "Fast set logging, progressive overload hints &amp; live rest timer — 100% offline.", accent: "#059669" },
  { raw: "01-dashboard.png", out: "02-dashboard.png", eyebrow: "10-INCH TABLET UI", title: "Today's Plan.<br/><span>Zero Login.</span>", sub: "Adaptive landscape NavigationRail with weekly streak, PRs &amp; quick actions.", accent: "#0369A1" },
  { raw: "03-exercise-library.png", out: "03-exercise-library.png", eyebrow: "110+ EXERCISES", title: "Organized.<br/><span>Filters Saved.</span>", sub: "Muscle-group accordions, HD video tags &amp; persistent search state.", accent: "#0369A1" },
  { raw: "05-body-reports.png", out: "04-body-reports.png", eyebrow: "BODY &amp; REPORTS", title: "Weight, BMI &amp;<br/><span>Period Reports.</span>", sub: "Daily to yearly summaries for volume, weight, height, age &amp; BMI — all local.", accent: "#B45309" },
];

for (const slide of TAB10_SLIDES) {
  renderHtml(
    `tab10-${slide.out}.html`,
    path.join(ROOT, `tablet-10in/${slide.out}`),
    2560,
    1600,
    `<!doctype html><html><head><meta charset="utf-8"><style>
      ${FONT_CSS}
      * { box-sizing: border-box; margin: 0; padding: 0; }
      html, body { width: 2560px; height: 1600px; overflow: hidden; background: #F4F7FB; font-family: 'Plus Jakarta Sans', sans-serif; color: #0F172A; }
      .stage {
        width: 2560px; height: 1600px; padding: 90px 100px;
        display: flex; align-items: center; justify-content: space-between; gap: 64px;
        background:
          radial-gradient(circle at 75% 20%, ${slide.accent}1E 0%, rgba(244,247,251,0) 48%),
          radial-gradient(circle at 12% 85%, rgba(16,185,129,0.12) 0%, rgba(244,247,251,0) 45%),
          linear-gradient(135deg, #FFFFFF 0%, #F4F7FB 58%, #EBF2FA 100%);
      }
      .left { width: 760px; display: flex; flex-direction: column; gap: 28px; }
      .brand { display: flex; align-items: center; gap: 18px; }
      .icon-box {
        width: 78px; height: 78px; border-radius: 22px;
        background: linear-gradient(155deg, #0EA5E9, #0369A1);
        display: flex; align-items: center; justify-content: center;
        box-shadow: 0 12px 30px rgba(3,105,161,0.28);
      }
      .brand-name { font-family: 'Outfit', sans-serif; font-size: 38px; font-weight: 800; color: #0F172A; }
      .eyebrow {
        align-self: flex-start;
        font-family: 'JetBrains Mono', monospace; font-size: 22px; font-weight: 700;
        letter-spacing: 0.14em; color: ${slide.accent};
        padding: 10px 22px; border-radius: 999px;
        background: #FFFFFF; border: 1.5px solid ${slide.accent}45;
      }
      h1 {
        font-family: 'Outfit', sans-serif; font-size: 90px; font-weight: 800;
        line-height: 1.04; letter-spacing: -0.03em; color: #0F172A;
      }
      h1 span { color: ${slide.accent}; }
      .sub { font-size: 34px; line-height: 1.4; color: #475569; max-width: 680px; font-weight: 500; }
      .tablet {
        width: 1520px; padding: 26px; border-radius: 44px;
        background: #0F172A;
        box-shadow: 0 40px 96px rgba(15,23,42,0.24);
      }
      .tablet img { width: 100%; border-radius: 24px; display: block; }
    </style></head><body>
      <div class="stage">
        <div class="left">
          <div class="brand">
            <div class="icon-box">${ICON_SVG(58, "#FFFFFF")}</div>
            <div class="brand-name">GymLedger</div>
          </div>
          <div class="eyebrow">${slide.eyebrow}</div>
          <h1>${slide.title}</h1>
          <p class="sub">${slide.sub}</p>
        </div>
        <div class="tablet"><img src="${dataUrlPng(`raw-captures/tablet-10in/${slide.raw}`)}"/></div>
      </div>
    </body></html>`
  );
}

fs.rmSync(TMP_DIR, { recursive: true, force: true });
console.log("ALL LIGHT-THEME PLAY STORE PNG ASSETS GENERATED.");
