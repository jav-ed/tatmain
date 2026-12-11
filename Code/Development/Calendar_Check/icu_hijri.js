// Gregorian to Hijri by ICU (the Intl of Node, no network), a second independent witness for the tabular counts and for Umm al-Qura.
//   node icu_hijri.js islamic-civil|islamic-tbla|islamic-umalqura <file with `yyyy-mm-dd ...` lines> <output file>
// ICU's `islamic-civil` is the tabular count with the Friday epoch, `islamic-tbla` the one with the Thursday epoch (the "astronomical" one). The output has the same lines
// as fetch_aladhan_hijri.py writes: `yyyy-mm-dd hijriYear hijriMonth hijriDay`, numbers only, and a first line that says what read it.
const fs = require("fs");
const [calendar, input, output] = process.argv.slice(2);
if (!calendar || !input || !output) throw new Error("usage: node icu_hijri.js <calendar> <dates file> <output file>");
const format = new Intl.DateTimeFormat(`en-u-ca-${calendar}-nu-latn`, { year: "numeric", month: "numeric", day: "numeric", timeZone: "UTC" });
const lines = [`# ICU ${process.versions.icu} in Node ${process.versions.node}, calendar=${calendar}`];
for (const line of fs.readFileSync(input, "utf8").split("\n")) {
  if (!line || line.startsWith("#")) continue;
  const [y, m, d] = line.split(" ")[0].split("-").map(Number);
  const parts = Object.fromEntries(format.formatToParts(new Date(Date.UTC(y, m - 1, d))).map((p) => [p.type, p.value]));
  if (parts.era && parts.era !== "AH") throw new Error(`${line}: ICU says era ${parts.era}, not AH`);
  lines.push(`${line.split(" ")[0]} ${parts.relatedYear ?? parts.year} ${parts.month} ${parts.day}`);
}
fs.writeFileSync(output, lines.join("\n") + "\n");
console.log("wrote", output, lines.length - 1, "days");
