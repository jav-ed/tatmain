// Offline playback only. Use the reviewed JS and WASM from Scratch, never an editor export.
const fs = require("node:fs");
const path = require("node:path");
const { createHash } = require("node:crypto");
const { strict: assert } = require("node:assert");
const { chromium } = require("playwright-core");

const scratch = path.resolve(__dirname, "../../../../Scratch");
const source = path.join(scratch, "Investigation/Rive_Independent");
const images = path.join(scratch, "Screenshots/Rive_Independent");
const bytes = name => fs.readFileSync(path.join(source, name));
const sha = data => createHash("sha256").update(data).digest("hex");

async function render(riv, compare, original) {
  const wasm = bytes("runtime/rive.wasm");
  const js = bytes("runtime/canvas_advanced.mjs");
  assert.equal(sha(js), "9defa015e4c29476c607b855ccc8816bbb017bbe967524081614c5de0c02a671", "Unexpected 2.59.0 JS");
  assert.equal(sha(wasm), "0a35ca6530ab7530459a02e54e4763b38e3417cd7d9bd82259eb7ceb2557af01", "Unexpected 2.59.0 WASM");
  fs.mkdirSync(images, { recursive: true });

  const browser = await chromium.launch({ executablePath: "/usr/bin/chromium", headless: true });
  try {
    const page = await browser.newPage({ offline: true, viewport: { width: 900, height: 504 } });
    const requests = [];
    const errors = [];
    page.on("pageerror", error => errors.push(error.message));
    page.on("console", event => {
      if (event.type() === "error") errors.push(event.text());
    });
    await page.route("**/*", route => {
      requests.push(route.request().url());
      return route.abort();
    });
    await page.setContent('<canvas width="900" height="504"></canvas>');
    const info = await page.evaluate(async ({ code, data, asset }) => {
      const decode = str => Uint8Array.from(atob(str), ch => ch.charCodeAt(0));
      const moduleUrl = URL.createObjectURL(new Blob([decode(code)], { type: "text/javascript" }));
      const { default: Rive } = await import(moduleUrl);
      const runtime = await Rive({ wasmBinary: decode(data).buffer });
      const file = await runtime.load(decode(asset), undefined, false);
      if (!file) throw Error("The runtime rejected dawn.riv");
      const board = file.defaultArtboard();
      const machine = new runtime.StateMachineInstance(board.stateMachineByIndex(0), board);
      const canvas = document.querySelector("canvas");
      const renderer = runtime.makeRenderer(canvas);

      // Only the engine draws. The probe advances its clock and reads back the result.
      window.step = (n, capture) => {
        machine.advanceAndApply(n === 0 ? 0 : 1 / 30);
        renderer.clear();
        renderer.save();
        board.draw(renderer);
        renderer.restore();
        renderer.flush();
        runtime.resolveAnimationFrame();
        const ctx = canvas.getContext("2d");
        const phase = Math.cos(2 * Math.PI * n / 180);
        const x = Math.round(520 - 14 * phase);
        const y = Math.round(159 + 40 * phase);
        // Probe both the moving sun and a fixed patch of the foreground, including the first frame.
        for (const [px, py, rgb] of [[x, y, [255, 236, 182]], [20, 485, [16, 36, 51]]]) {
          const pixel = ctx.getImageData(px, py, 1, 1).data;
          if (pixel[3] !== 255 || rgb.some((v, i) => Math.abs(v - pixel[i]) > 2)) {
            throw Error("Frame " + n + " unexpected pixel at " + [px, py] + ": " + pixel);
          }
        }
        return capture ? canvas.toDataURL("image/png").split(",")[1] : null;
      };
      return { artboard: board.name, timelines: board.animationCount(), machines: board.stateMachineCount(),
        animation: board.animationByIndex(0).name, machine: board.stateMachineByIndex(0).name };
    }, { code: js.toString("base64"), data: wasm.toString("base64"), asset: riv.toString("base64") });

    assert.deepEqual(info, { artboard: "Dawn", timelines: 1, machines: 1, animation: "Breathe", machine: "Sky" });
    const all = process.argv.includes("--frames");
    const hashes = new Set();
    const frames = [];
    for (let n = 0; n <= 180; n++) {
      const frame = await page.evaluate(([n, record]) => window.step(n, record), [n, compare || all || n % 45 === 0]);
      if (frame) {
        const png = Buffer.from(frame, "base64");
        if (compare) frames.push(sha(png));
        if (original && (all || n % 45 === 0)) {
          fs.writeFileSync(path.join(images, "frame-" + String(n).padStart(3, "0") + ".png"), png);
        }
        hashes.add(sha(png));
      }
    }
    assert.deepEqual(errors, [], "Engine reported errors");
    assert.deepEqual(requests, [], "Playback attempted to contact a network service");
    assert.ok(hashes.size >= 4, "Expected visible changes through the cycle");
    console.log(JSON.stringify({ ...info, bytes: riv.length, sha256: sha(riv), chromium: browser.version(),
      checkedFrames: 181, distinctCaptures: hashes.size, requests, errors }, null, 2));
    return frames;
  } finally {
    await browser.close();
  }
}

async function run() {
  const index = process.argv.indexOf("--compare-openrive");
  if (index === -1) return render(bytes("dawn.riv"), false, true);
  const target = process.argv[index + 1];
  assert.ok(target, "Expected --compare-openrive followed by the generated Dawn.riv path");
  const candidate = fs.readFileSync(target);
  const original = bytes("dawn.riv");
  assert.notEqual(sha(candidate), sha(original), "Expected two different encodings of Dawn");
  const reference = await render(original, true, true);
  const actual = await render(candidate, true, false);
  assert.equal(actual.length, 181);
  actual.forEach((hash, frame) => assert.equal(hash, reference[frame], "Dawn differs at frame " + frame));
  console.log("Both encodings rendered identically across all 181 frames.");
}

run().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
