// Replay the unmodified signed Harbour fixture in real time, starting at its first frame.
const fs = require("node:fs");
const path = require("node:path");
const { createHash } = require("node:crypto");
const { strict: assert } = require("node:assert");
const { chromium } = require("playwright-core");

const scratch = path.resolve(__dirname, "../../../../../Scratch");
const source = path.join(scratch, "Investigation/Rive_Independent");
const captures = path.join(scratch, "Screenshots/Rive_Harbour");
const bytes = name => fs.readFileSync(path.join(source, name));
const sha = data => createHash("sha256").update(data).digest("hex");

async function run() {
  const wasm = bytes("runtime/rive.wasm");
  const js = bytes("runtime/canvas_advanced.mjs");
  const riv = fs.readFileSync(path.join(scratch, "Investigation/Rive_CLI_1_14_1/Harbour.riv"));
  assert.equal(sha(riv), "74e13b527e60a5a8b2037afb2935442d296f9d30feb47fd1bbb16cdfa00ef951", "Expected original signed Harbour file");
  assert.equal(sha(js), "9defa015e4c29476c607b855ccc8816bbb017bbe967524081614c5de0c02a671", "Unexpected 2.59.0 JS");
  assert.equal(sha(wasm), "0a35ca6530ab7530459a02e54e4763b38e3417cd7d9bd82259eb7ceb2557af01", "Unexpected 2.59.0 WASM");
  fs.mkdirSync(captures, { recursive: true });
  const images = fs.mkdtempSync(path.join(captures, "run-"));

  const browser = await chromium.launch({ executablePath: "/usr/bin/chromium", headless: true });
  try {
    const page = await browser.newPage({ offline: true, viewport: { width: 360, height: 202 } });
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
    await page.setContent('<canvas width="360" height="202"></canvas>');
    const info = await page.evaluate(async ({ code, data, asset }) => {
      const decode = str => Uint8Array.from(atob(str), ch => ch.charCodeAt(0));
      const moduleUrl = URL.createObjectURL(new Blob([decode(code)], { type: "text/javascript" }));
      const { default: Rive } = await import(moduleUrl);
      const runtime = await Rive({ wasmBinary: decode(data).buffer });
      const file = await runtime.load(decode(asset), undefined, false);
      if (!file) throw Error("The runtime rejected Harbour.riv");
      const board = file.defaultArtboard();
      const machine = board.stateMachineCount() > 0
        ? new runtime.StateMachineInstance(board.stateMachineByIndex(0), board)
        : null;
      const canvas = document.querySelector("canvas");
      const renderer = runtime.makeRenderer(canvas);
      // The splash uses elapsed wall time. Never skip forward before the initial draw.
      const samples = [];
      const ctx = canvas.getContext("2d");
      let previous;
      const started = performance.now();
      let next = 0;
      do {
        const now = performance.now();
        const elapsed = now - started;
        const dt = previous === undefined ? 0 : (now - previous) / 1000;
        previous = now;
        if (machine) machine.advanceAndApply(dt);
        else board.advance(dt);
        renderer.clear();
        renderer.save();
        board.draw(renderer);
        renderer.restore();
        renderer.flush();
        runtime.resolveAnimationFrame();
        if (elapsed >= next) {
          const sky = Array.from(ctx.getImageData(10, 10, 1, 1).data);
          samples.push({ ms: Math.round(elapsed), sky, png: canvas.toDataURL("image/png").split(",")[1] });
          next += 250;
        }
        await new Promise(resolve => requestAnimationFrame(resolve));
      } while (next <= 6000);
      return { name: board.name, machines: board.stateMachineCount(), samples };
    }, { code: js.toString("base64"), data: wasm.toString("base64"), asset: riv.toString("base64") });
    for (const { ms, png } of info.samples) {
      fs.writeFileSync(path.join(images, String(ms).padStart(4, "0") + ".png"), Buffer.from(png, "base64"));
    }
    // Timing is a sample. Inspect the captured images to identify the logo.
    const firstSky = info.samples.find(({ sky }) => sky.every((v, i) => Math.abs(v - [146, 86, 102, 255][i]) <= 3));
    console.log({ name: info.name, machines: info.machines, captures: info.samples.length,
      images, firstSkyMs: firstSky?.ms,
      browser: browser.version(), requests, errors });
    assert.equal(info.name, "Harbour");
    assert.ok(firstSky, "Harbour never appeared during the six-second check");
    assert.deepEqual(errors, [], "Runtime reported errors");
    assert.deepEqual(requests, [], "Unexpected network requests during offline playback");
  } finally {
    await browser.close();
  }
}

run().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
