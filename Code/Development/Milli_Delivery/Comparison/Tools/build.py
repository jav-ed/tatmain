"""Build matched D8/R8 decoder hosts; count native decoder ABIs explicitly in APK cost."""
import os
from pathlib import Path
import shutil
import zipfile

from common import HERE, OUT, ROOT, REPO, SDK, KINDS, PREFIX, inputs, read, write, run, sha, compilation_guard
from dependencies import prepare


def package(folder, dex, native, tool, password):
    unsigned = folder / "unsigned.apk"
    run([tool / "aapt2", "link", "-I", Path(SDK) / "platforms/android-37.0/android.jar", "--manifest", folder / "manifest.xml",
         "-A", folder / "assets", "-o", unsigned], log=folder / "aapt.log", timeout=60)
    with zipfile.ZipFile(unsigned, "a", compression=zipfile.ZIP_DEFLATED) as archive:
        for path in sorted(dex.glob("*.dex")):
            archive.write(path, path.name)
        for abi, path in native.items():
            archive.write(path, f"lib/{abi}/{path.name}")
    aligned, apk = folder / "aligned.apk", folder / "probe.apk"
    run([tool / "zipalign", "-f", "4", unsigned, aligned])
    run([tool / "apksigner", "sign", "--ks", ROOT / "Private/probe.p12", "--ks-pass", f"file:{password}", "--out", apk, aligned], log=folder / "sign.log")
    run([tool / "apksigner", "verify", apk], log=folder / "verify.log")
    with zipfile.ZipFile(apk) as archive:
        names = archive.namelist()
        if any(name.endswith((".jsonl", ".xz", ".br", ".zst")) for name in names):
            raise RuntimeError("Probe APK unexpectedly bundles a payload")
        native_bytes = {info.filename: {"raw_bytes": info.file_size, "zip_bytes": info.compress_size}
                        for info in archive.infolist() if info.filename.startswith("lib/")}
    return {"path": str(apk), "bytes": apk.stat().st_size, "sha256": sha(apk), "native": native_bytes}


def build():
    payloads = inputs()
    dependencies = prepare()
    tool = Path(SDK) / "build-tools/36.0.0"
    platform = Path(SDK) / "platforms/android-37.0/android.jar"
    password = ROOT / "Private/apk-password.txt"
    if not password.is_file() or not (ROOT / "Private/probe.p12").is_file():
        raise RuntimeError("Use the existing delivery preparation to create restricted development signing inputs")
    result = {"sdk": 37, "min_api": 24, "build_tools": "36.0.0", "java": run(["java", "-version"]).stderr.splitlines()[0],
              "payloads": payloads, "dependencies": dependencies, "variants": {}, "source_sha256": {
                  str(path.relative_to(REPO)): sha(path) for path in sorted(HERE.rglob("*")) if path.suffix in (".py", ".java")}}
    with compilation_guard():
        for codec in KINDS:
            work = OUT / "Build" / codec
            if work.exists(): shutil.rmtree(work)
            work.mkdir(parents=True)
            sources = sorted((HERE / "Android/Common").glob("*.java")) + [HERE / f"Android/Decoders/{codec}.java"]
            classes = work / "classes"; classes.mkdir()
            jars = list(map(Path, dependencies[codec]["jars"]))
            provided = list(map(Path, dependencies[codec].get("provided_jars", [])))
            run(["javac", "--release", "8", "-cp", os.pathsep.join(map(str, [platform, *jars, *provided])), "-d", classes, *sources], log=work / "javac.log", timeout=90)
            host = work / "host.jar"
            run(["jar", "--create", "--file", host, "--date", "2026-10-27T00:00:00Z", "-C", classes, "."])
            rules = work / "rules.pro"
            # Google's decoder locates DictionaryData through a computed Class.forName string.
            rules.write_text("-keep class quran.codecs.** { *; }\n-keep class com.github.luben.zstd.** { *; }\n"
                             "-keep class org.brotli.dec.DictionaryData { *; }\n-dontobfuscate\n")
            result["variants"][codec] = {}
            for shrink in ("d8", "r8"):
                dex = work / shrink; dex.mkdir()
                command = ["java", "-Xmx768m", "-cp", tool / "lib/d8.jar", f"com.android.tools.r8.{shrink.upper()}",
                           "--release", "--min-api", "24", "--lib", platform, "--output", dex]
                for library in provided: command += ["--lib", library]
                if shrink == "r8": command += ["--pg-conf", rules]
                run([*command, host, *jars], log=work / f"{shrink}.log", timeout=180)
                choices = {"x86_64": {}}
                if codec == "zstd":
                    all_native = {abi: OUT / "Deps" / row["file"] for abi, row in dependencies[codec]["native"].items()}
                    choices = {abi: {abi: path} for abi, path in all_native.items()}
                    choices["all"] = all_native
                result["variants"][codec][shrink] = {}
                for abi, native in choices.items():
                    folder = work / f"{shrink}-{abi}"; folder.mkdir()
                    assets = folder / "assets"; assets.mkdir()
                    write(assets / "payloads.json", payloads)
                    (folder / "manifest.xml").write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{PREFIX}.{codec}" android:versionCode="1" android:versionName="1">
<uses-sdk android:minSdkVersion="24" android:targetSdkVersion="37" />
<application android:label="Codec comparison" android:debuggable="true" android:allowBackup="false" android:extractNativeLibs="true" />
<instrumentation android:name="quran.codecs.Probe" android:targetPackage="{PREFIX}.{codec}" android:functionalTest="true" />
</manifest>''')
                    result["variants"][codec][shrink][abi] = package(folder, dex, native, tool, password)
            print(f"Built matched decoder APKs: {codec}", flush=True)
    write(OUT / "build.json", result)
    return result
