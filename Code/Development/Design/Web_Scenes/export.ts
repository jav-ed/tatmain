// Writes the adhan scenes of Tatmain_Web as plain data for a GL renderer on the phone:
//   bun export.ts <Tatmain_Web root> <output folder> <lab|app>
// Run by import_into_app.py (the app) and MotionLab/art/web_scenes.py (the prototype), which resolve the website.
// The website is only read, never written. "app" rounds every number to the Float the GPU gets anyway and keeps
// a sample of Al-Aqsa's reference cloth (for the app's test), so the files stay small in git and the APK.
//
// The shaders and the geometry come from the website's own modules, so the phone draws exactly
// what the web draws and nothing is retyped (Investigation/Ui_Assets/Animation/Web_Scenes).
import { mkdirSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const [web, out, mode] = process.argv.slice(2);
if (!web || !out || (mode !== "lab" && mode !== "app")) throw Error("Usage: bun export.ts <Tatmain_Web root> <output folder> <lab|app>");
const app = mode === "app";
// Every 17th cloth point: enough to catch a wrong port anywhere on the cloth, a few kilobytes instead of 3 MB.
const SAMPLE = 17;
const sampled = (values: ArrayLike<number>) => Array.from(values).filter((_, i) => Math.floor(i / 3) % SAMPLE === 0);
const adhan = join(web, "src/Scripts/Browser_Client/Adhan");

const three = await import(join(web, "node_modules/three/build/three.module.js"));
const { createPainting } = await import(join(adhan, "Landscapes/painting.ts"));
const { vertex, fragment } = await import(join(adhan, "Fjord/curtains.ts"));
const { light } = await import(join(adhan, "Fjord/light.ts"));
const { createAqsa } = await import(join(adhan, "Landscapes/Aqsa/scene.ts"));

// The full-screen vertex shader written inline in renderer.ts for the Fjord's tone pass.
const toneVertex = "varying vec2 coord; void main(){coord=uv; gl_Position=vec4(position.xy,0.,1.);}";

type Uniforms = Record<string, { value: unknown }>;

// Uniforms the phone feeds every frame are named only; a fixed number (a curtain's layer) travels as its value,
// and so does `overlay`, which the website chooses once per scene (light only, or the whole picture).
function uniforms(all: Uniforms) {
  const fixed: Record<string, number> = {};
  for (const [name, u] of Object.entries(all)) {
    if (typeof u.value === "number" && name === "layer") fixed[name] = u.value;
    if (typeof u.value === "boolean" && name === "overlay") fixed[name] = u.value ? 1 : 0;
  }
  return { names: Object.keys(all), fixed };
}

// Three.js turns NormalBlending off for a material that is not transparent (WebGLState.setMaterial).
function blending(material: any) {
  if (material.blending === three.NoBlending) return "none";
  if (material.blending === three.AdditiveBlending) return "additive";
  if (material.blending === three.NormalBlending) return material.transparent ? "normal" : "none";
  throw Error(`Unsupported blending ${material.blending} in ${material.name || "a scene material"}`);
}

function mesh(object: any) {
  const geometry = object.geometry;
  const attributes: Record<string, { size: number; count: number; data: number[] }> = {};
  // DynamicDrawUsage is Three.js's own mark for a geometry rewritten every frame (the Al-Aqsa cloth).
  const live = geometry.attributes.position.usage === three.DynamicDrawUsage;
  for (const [name, attribute] of Object.entries<any>(geometry.attributes)) {
    // The app computes a live cloth's points and normals itself every frame, so it needs only their count.
    const computed = app && live && (name === "position" || name === "normal");
    attributes[name] = { size: attribute.itemSize, count: attribute.count, data: computed ? [] : Array.from(attribute.array as ArrayLike<number>) };
  }
  if (!geometry.index) throw Error("Every scene mesh is indexed in the website; this one is not.");
  const material = object.material;
  return {
    vertex: material.vertexShader as string,
    fragment: material.fragmentShader as string,
    defines: Object.entries(material.defines ?? {}).map(([k, v]) => `#define ${k} ${v}`),
    blending: blending(material),
    depthTest: material.depthTest as boolean,
    depthWrite: material.depthWrite as boolean,
    uniforms: uniforms(material.uniforms),
    attributes,
    live,
    index: Array.from(geometry.index.array as ArrayLike<number>),
  };
}

// Three.js draws opaque meshes before transparent ones, each group by renderOrder, then in the order they were made.
function ordered(scene: any) {
  const meshes: any[] = [];
  scene.traverse((o: any) => o.isMesh && meshes.push(o));
  const byOrder = (a: any, b: any) => a.renderOrder - b.renderOrder || a.id - b.id;
  const opaque = meshes.filter((m) => !m.material.transparent).sort(byOrder);
  const transparent = meshes.filter((m) => m.material.transparent).sort(byOrder);
  return [...opaque, ...transparent].map(mesh);
}

// renderer.ts decides which painting scenes draw only their light (screened over the painting, as the page's CSS
// does) and which draw the whole picture, because their leaves move (Andalusia's garden, 2026-12-18). Its rule is
// read from its own line, so a scene the colleague gives moving leaves follows here; a changed line fails loudly.
const renderer = await Bun.file(join(adhan, "Landscapes/renderer.ts")).text();
const rule = renderer.match(/const lightOnly = this\.overlay((?: && place !== "[\w-]+")*);/);
if (!rule) throw Error("Landscapes/renderer.ts no longer says `const lightOnly = this.overlay && place !== \"…\"`; teach export.ts its new rule.");
const wholePicture = new Set([...rule[1].matchAll(/place !== "([\w-]+)"/g)].map((m) => m[1]));

function paintingScene(place: string) {
  const fake = { value: new three.Texture() };
  const lightOnly = !wholePicture.has(place);
  const { scene } = createPainting(place, fake, { value: 1 }, lightOnly);
  const target = lightOnly ? "light" : "frame";
  return { frame: "painting", composite: lightOnly ? "screen" : "copy", passes: [{ target, mipmaps: false, depth: false, meshes: ordered(scene) }] };
}

// Al-Aqsa draws the whole picture itself, at the screen's shape, with the cloth in front (renderer.ts draw).
// Its cloth moves by JavaScript every frame, so the phone ports that code; the reference frames below,
// made here by the website's own update(), let the port prove itself (the motion lab before it draws, the app in AqsaClothTest).
function aqsa() {
  // Both Al-Aqsa portraits are 863×1823 (backgrounds.json); the phone checks its painting against this.
  const portrait = { naturalWidth: 863, naturalHeight: 1823 };
  const shot = createAqsa({ value: { image: portrait } });
  const [field, branch, cloth] = shot.scene.children;
  const cases = [];
  for (const [seconds, width, height, twilight] of [[0, 743, 1610, false], [20, 743, 1610, false], [31.5, 743, 1610, true]] as const) {
    shot.update(seconds, width, height, twilight, 1, false);
    const u = field.material.uniforms, o = branch.material.uniforms;
    cases.push({
      seconds, width, height, twilight,
      crop: u.crop.value.toArray(), hoist: u.hoist.value.toArray(), vertical: u.vertical.value,
      anchor: o.anchor.value.toArray(), ratio: o.ratio.value,
      every: app ? SAMPLE : 1,
      position: app ? sampled(cloth.geometry.attributes.position.array) : Array.from(cloth.geometry.attributes.position.array as Float32Array),
      normal: app ? sampled(cloth.geometry.attributes.normal.array) : Array.from(cloth.geometry.attributes.normal.array as Float32Array),
    });
  }
  return { frame: "screen", composite: "copy", reference: cases, passes: [{ target: "frame", mipmaps: false, depth: true, meshes: ordered(shot.scene) }] };
}

// Mirrors the Night constructor in renderer.ts: three curtains into an emission texture, then the tone pass.
function fjord() {
  const camera = new three.PerspectiveCamera((2 * Math.atan(0.5) * 180) / Math.PI, 16 / 9, 0.1, 15);
  camera.updateProjectionMatrix();
  const grid = new three.PlaneGeometry(1, 1, 1120, 1);
  const bands = new three.Scene();
  for (let i = 0; i < 3; i++) {
    const material = new three.ShaderMaterial({
      uniforms: { seconds: { value: 0 }, portrait: { value: 0 }, layer: { value: i } },
      vertexShader: vertex, fragmentShader: fragment, transparent: true, blending: three.AdditiveBlending,
    });
    bands.add(new three.Mesh(grid, material));
  }
  const sky = new three.Scene();
  sky.add(new three.Mesh(new three.PlaneGeometry(2, 2), new three.ShaderMaterial({
    uniforms: { overlay: { value: true }, emission: { value: null }, painting: { value: null }, portrait: { value: 0 }, seconds: { value: 0 }, intensity: { value: 1 } },
    vertexShader: toneVertex, fragmentShader: light, blending: three.NoBlending,
  })));
  return {
    frame: "painting", composite: "screen",
    projection: camera.projectionMatrix.elements as number[],
    passes: [
      { target: "emission", mipmaps: true, depth: false, meshes: ordered(bands) },
      { target: "light", mipmaps: false, depth: false, meshes: ordered(sky) },
    ],
  };
}

mkdirSync(out, { recursive: true });
const painted = ["makkah", "madinah", "java", "sahel", "andalusia", "dusk"];
const scenes: Record<string, object> = { ...Object.fromEntries(painted.map((p) => [p, paintingScene(p)])), fjord: fjord(), aqsa: aqsa() };
// Float32 written as its shortest decimal: the same value on the GPU, half the characters of a double.
const float32 = (_: string, v: unknown) => (app && typeof v === "number" && !Number.isInteger(v) ? Number(Math.fround(v).toPrecision(9)) : v);
for (const [name, scene] of Object.entries(scenes)) writeFileSync(join(out, `${name}.json`), JSON.stringify({ source: "Tatmain_Web", ...scene }, float32));
console.log(`web_scenes: wrote ${Object.keys(scenes).join(", ")} to ${out}`);
