// Runs in a temporary sandbox alongside the pinned OpenRive source, using Bun offline.
import { importRml } from "./src/rml";
import { exportRiv } from "./src/document";

for (const name of ["Harbour", "Dawn"]) {
    const source = await Bun.file(`${name}/scene.rml`).text();
    const { doc, warnings } = importRml(source, { keepAnimationNames: true });
    if (warnings.length) throw new Error(`${name} importer warnings: ${warnings.join(", ")}`);
    const bytes = exportRiv(doc);
    if (new TextDecoder().decode(bytes.slice(0, 4)) !== "RIVE") throw new Error(`Invalid ${name} header`);
    await Bun.write(`${name}.riv`, bytes);
    console.log(`${name}: ${bytes.length} bytes`);
}
